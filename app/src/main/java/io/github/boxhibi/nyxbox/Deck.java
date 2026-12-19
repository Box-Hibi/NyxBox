package io.github.boxhibi.nyxbox;

import android.app.PendingIntent;
import android.content.*;
import android.media.audiofx.*;
import android.net.Uri;
import android.os.*;

import androidx.media3.common.*;
import androidx.media3.datasource.*;
import android.net.ConnectivityManager;
import androidx.media3.database.StandaloneDatabaseProvider;
import androidx.media3.datasource.cache.*;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy;
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy;

import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;



import androidx.media3.session.*;
import java.io.IOException;

import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** MediaSession owns playback. Leaving the Activity never destroys the queue. */
public final class Deck extends MediaLibraryService implements Player.Listener {
    final HibiRadio radio=new HibiRadio(this);
    boolean videoOpen(){return !visualId.isEmpty();}
    final Handler main=new Handler(Looper.getMainLooper());
    final ExecutorService downloads=Executors.newSingleThreadExecutor();
    final Set<String> coversInFlight=ConcurrentHashMap.newKeySet();
    void repairCover(JSONObject song){
        String id=song.optString("id");
        if(!id.startsWith("https://")||!vault.audio(id).isFile()||vault.art(id).exists()||!coversInFlight.add(id))return;
        downloads.execute(()->{
            try{vault.keepCover(song);}
            finally{coversInFlight.remove(id);}
            if(vault.art(id).isFile())main.post(()->{
                if(ui!=null)ui.event("library",vault.library());
            });
        });
    }
    final Set<String> pending=ConcurrentHashMap.newKeySet();
    final class Link extends Binder { Deck get(){return Deck.this;} }
    final Link link=new Link();
    interface Listener { void event(String event,Object data); }
    Listener ui;
    ExoPlayer player;
    MediaLibrarySession session;
    final LibraryBridge browser=new LibraryBridge(this);
    Vault vault;
    Mixer mix;
    final FloatControls bubble=new FloatControls(this);
    final VerseWidget.Sync verses=new VerseWidget.Sync(this);
    SharedPreferences prefs;
    Equalizer eq;
    BassBoost bass;
    Virtualizer surround;
    int effectSession=-1;
    long sleepAt;
    boolean endTrack;
    volatile boolean low;
    String error="";
    volatile int videoHeight=720;
    ExoPlayer screen;
    private String visualId="",visualTrack="";
    boolean alternate,videoReady;
    long visualOffset;
    final Meter meter=new Meter();
    boolean hiddenVideo;
    void backgroundVideo(boolean hidden){
        hiddenVideo=hidden;
        if(!visualId.isEmpty())syncScreen.run();
    }
    final Runnable syncScreen=new Runnable(){
        @Override public void run(){
            main.removeCallbacks(this);
            if(visualId.isEmpty())return;
            if(hiddenVideo){screen.pause();return;}
            long desired=Math.max(0,player.getCurrentPosition()+visualOffset);
            boolean inside=screen.getDuration()<=0||desired<screen.getDuration();
            if(inside&&screen.getPlaybackState()!=Player.STATE_BUFFERING&&Math.abs(screen.getCurrentPosition()-desired)>320)
                screen.seekTo(desired);
            screen.setPlayWhenReady(inside&&player.isPlaying()&&player.getCurrentPosition()+visualOffset>=0);
            if(!screen.getPlaybackParameters().equals(player.getPlaybackParameters()))
                screen.setPlaybackParameters(player.getPlaybackParameters());
            main.postDelayed(this,350);
        }
    };
    int rev=1;
    int failures,generation;
    boolean recovering;
    final ExecutorService prefetch=Executors.newSingleThreadExecutor();
    volatile CacheWriter writer;
    volatile int warmGeneration;
    Future<?> warmer;
    CacheDataSource.Factory network;
    static SimpleCache mediaCache;
    static final SongCache.Limit limit=new SongCache.Limit();
    SongCache disk;
    static synchronized SimpleCache cache(Context context){
        if(mediaCache==null){
            Context app=context.getApplicationContext();
            mediaCache=new SimpleCache(new java.io.File(app.getCacheDir(),"audio"),
                limit,new StandaloneDatabaseProvider(app));
        }
        return mediaCache;
    }
    final NetworkPolicy monitor=new NetworkPolicy();
    final android.util.LruCache<String,Boolean> openedQuality=new android.util.LruCache<>(10);
    volatile boolean automatic=true,mobileWarm;
    volatile long cautiousUntil;
    androidx.media3.exoplayer.upstream.DefaultBandwidthMeter bandwidth;
    boolean economy(){
        ConnectivityManager cm=getSystemService(ConnectivityManager.class);
        var caps=cm==null?null:cm.getNetworkCapabilities(cm.getActiveNetwork());
        return NetworkPolicy.economy(low,automatic,bandwidth.getBitrateEstimate(),
            caps==null?0:caps.getLinkDownstreamBandwidthKbps(),SystemClock.elapsedRealtime()<cautiousUntil);
    }
    // A progressive reader can reopen ranges of the same file. Keep its encoding
    // stable, but never lend the resolved URL to another playback of the song.
    final class AudioReader {
        private String track;
        private Catalog.Source source;
        Catalog.Source resolve(String id)throws Exception{
            if(id.equals(track)&&source!=null)return source;
            boolean eco=economy();
            Catalog.Source selected=disk.complete(id);
            if(selected==null)selected=Catalog.resolve(id,eco,false);
            disk.remember(id,selected.key);
            openedQuality.put(id,eco);
            track=id;
            source=selected;
            return selected;
        }
    }
    final Runnable watchdog=new Runnable(){
        @Override public void run(){
            int state=player.getPlaybackState();
            boolean eligible=player.getPlayWhenReady()&&!recovering&&current().startsWith("https://")
                &&player.getPlaybackSuppressionReason()==Player.PLAYBACK_SUPPRESSION_REASON_NONE
                &&(state==Player.STATE_BUFFERING||state==Player.STATE_READY);
            if(monitor.stalled(SystemClock.elapsedRealtime(),eligible,state==Player.STATE_BUFFERING,
                    player.getCurrentPosition(),player.getBufferedPosition())&&!vault.audio(current()).isFile()){
                recoverSource(true);
            }
            if(player.getPlayWhenReady()&&player.getPlaybackState()!=Player.STATE_ENDED)main.postDelayed(this,2000);
        }
    };
    boolean allowWarm(ConnectivityManager cm){
        return cm!=null && cm.getActiveNetwork()!=null && !low
            && (!cm.isActiveNetworkMetered() || mobileWarm && cm.getRestrictBackgroundStatus()!=ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED);
    }
    List<String> upcoming(){
        List<String> result=new ArrayList<>();
        Timeline timeline=player.getCurrentTimeline();
        int at=player.getCurrentMediaItemIndex();
        if(timeline.isEmpty()||at<0||at>=timeline.getWindowCount())return result;
        for(int n=0;n<3;n++){
            at=timeline.getNextWindowIndex(at,player.getRepeatMode(),player.getShuffleModeEnabled());
            if(at==C.INDEX_UNSET||at==player.getCurrentMediaItemIndex())break;
            String id=player.getMediaItemAt(at).mediaId;
            if(!result.contains(id))result.add(id);
        }
        return result;
    }
    final Runnable warmNext=this::preload;
    private void preload(){
        ConnectivityManager cm=getSystemService(ConnectivityManager.class);
        if(!player.isPlaying()||!allowWarm(cm)||endTrack||player.getRepeatMode()==Player.REPEAT_MODE_ONE)return;
        List<String> ids=upcoming();
        if(ids.isEmpty())return;
        long duration=player.getDuration(),ahead=player.getTotalBufferedDuration();
        long remaining=duration>0?duration-player.getCurrentPosition():Long.MAX_VALUE;
        boolean metered=cm.isActiveNetworkMetered(),eco=economy();
        int bytes=NetworkPolicy.warmBytes(metered,eco,ahead,remaining,bandwidth.getBitrateEstimate());
        if(bytes==0){if(remaining>1500)main.postDelayed(warmNext,2000);return;}
        boolean extended=!metered&&(remaining<=ahead+600||ahead>=45000&&!eco);
        int ticket=warmGeneration;
        warmer=prefetch.submit(()->{
            boolean incomplete=false;
            // Seed the first seconds of all three before filling longer recordings.
            for(int pass=0;pass<(extended?2:1);pass++)for(String id:ids){
                if(ticket!=warmGeneration||!allowWarm(cm)||metered!=cm.isActiveNetworkMetered())return;
                if(!id.startsWith("https://")||vault.audio(id).isFile()||disk.complete(id)!=null)continue;
                try{
                    Catalog.Source src=Catalog.resolve(id,eco,false);
                    if(ticket!=warmGeneration)return;
                    disk.remember(id,src.key);
                    long n=pass==0?bytes:Math.min(32*SongCache.MB,limit.max/10);
                    long len=ContentMetadata.getContentLength(mediaCache.getContentMetadata(src.key));
                    if(len>0)n=Math.min(n,len);
                    if(mediaCache.isCached(src.key,0,n))continue;
                    DataSpec spec=new DataSpec.Builder().setUri(src.url).setKey(src.key).setLength(n).build();
                    CacheWriter task=new CacheWriter(network.createDataSource(),spec,null,
                        (total,cached,increment)->{
                            if(ticket!=warmGeneration||!allowWarm(cm)||metered!=cm.isActiveNetworkMetered()){
                                CacheWriter w=writer;if(w!=null)w.cancel();
                            }
                        });
                    writer=task;
                    if(ticket==warmGeneration)task.cache();
                }catch(Exception|LinkageError ignored){incomplete=true;}
                finally{writer=null;}
            }
            if(ticket==warmGeneration&&(incomplete||!extended&&!metered)){
                main.post(()->{if(ticket==warmGeneration)main.postDelayed(warmNext,10000);});
            }
        });
    }
    void cancelWarm(){
        main.removeCallbacks(warmNext);warmGeneration++;
        CacheWriter task=writer;if(task!=null)task.cancel();
        if(warmer!=null)warmer.cancel(false);
    }
    void scheduleWarm(){
        cancelWarm();
        disk.window(current(),upcoming());
        prefetch.execute(()->disk.trim(false));
        if(!low&&player.isPlaying())main.postDelayed(warmNext,900);
    }
    private boolean waitingNetwork;
    private boolean connected(){
        ConnectivityManager cm=getSystemService(ConnectivityManager.class);
        var caps=cm==null?null:cm.getNetworkCapabilities(cm.getActiveNetwork());
        return caps!=null&&caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }
    final Runnable reconnect=new Runnable(){
        @Override public void run(){
            if(!waitingNetwork||!player.getPlayWhenReady())return;
            if(!connected()){main.postDelayed(this,3000);return;}
            waitingNetwork=false;recovering=false;failures=0;
            recoverSource(true);
        }
    };
    void cancelRecovery(){waitingNetwork=false;main.removeCallbacks(reconnect);monitor.reset();generation++;recovering=false;failures=0;}
    final Runnable stable=()->{if(player.isPlaying())failures=0;};
    @Override public void onIsPlayingChanged(boolean playing){
        main.removeCallbacks(stable);
        if(playing)main.postDelayed(stable,20000);
    }
    @Override public void onPlayWhenReadyChanged(boolean play,int reason){
        if(!play)cancelRecovery();
        main.removeCallbacks(watchdog);if(play)main.postDelayed(watchdog,2000);
    }
    final Runnable sleep=()->{player.pause(); sleepAt=0; changed();};
    final Runnable savePoint=new Runnable(){
        public void run(){
            if(player.isPlaying()){
                save(false);
                count();
            }
            main.postDelayed(this,5000);
        }
    };
    @Override public void onCreate(){
        super.onCreate();
        vault=new Vault(this); prefs=getSharedPreferences("session",0);
        disk=new SongCache(this,cache(this),limit);
        bandwidth=androidx.media3.exoplayer.upstream.DefaultBandwidthMeter.getSingletonInstance(this);
        automatic=prefs.getBoolean("automatic",true);mobileWarm=prefs.getBoolean("mobileWarm",false);
        low=prefs.getBoolean("low",false);videoHeight=prefs.getInt("height",720);
        DefaultHttpDataSource.Factory http=new DefaultHttpDataSource.Factory().setUserAgent(Catalog.UA)
            .setConnectTimeoutMs(6500).setReadTimeoutMs(10000);
        network=new CacheDataSource.Factory().setCache(cache(this)).setUpstreamDataSourceFactory(http)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR);
        var upstream=new DefaultDataSource.Factory(this,network);
        DataSource.Factory sources=()->{
            AudioReader reader=new AudioReader();
            return new ResolvingDataSource.Factory(upstream,spec->{
                if(!"nyx".equals(spec.uri.getScheme())) return spec;
                String id=spec.uri.getQueryParameter("id");
                boolean split="video".equals(spec.uri.getHost());
                boolean visual=split||"mux".equals(spec.uri.getHost());
                try {
                    Uri local=visual?null:vault.local(id);
                    if(local!=null) return spec.withUri(local);
                    Catalog.Source s=visual?Catalog.resolve(id,low,true,split,low?360:videoHeight):reader.resolve(id);
                    return spec.buildUpon().setUri(Uri.parse(s.url)).setKey(s.key).build();
                } catch(Exception | LinkageError ex){throw new IOException("No se pudo abrir el audio",ex);}
            }).createDataSource();
        };
        // Recovery below owns the retry budget. Avoid stacking long waits in both layers.
        var policy=new DefaultLoadErrorHandlingPolicy(0){
            @Override public long getRetryDelayMsFor(LoadErrorHandlingPolicy.LoadErrorInfo info){return C.TIME_UNSET;}
        };
        var load=new DefaultLoadControl.Builder().setBufferDurationsMs(25000,125000,3400,5700).setPrioritizeTimeOverSizeThresholds(true).build();
        var renderers=new androidx.media3.exoplayer.DefaultRenderersFactory(this){
            @Override protected androidx.media3.exoplayer.audio.AudioSink buildAudioSink(Context c,boolean floating,boolean params){
                return new androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(c)
                    .setAudioProcessors(new androidx.media3.common.audio.AudioProcessor[]{
                        new androidx.media3.exoplayer.audio.TeeAudioProcessor(meter)}).build();
            }
        };
        var notices=new DefaultMediaNotificationProvider.Builder(this).build();
        notices.setSmallIcon(R.drawable.cat_notice);setMediaNotificationProvider(notices);
        screen=new ExoPlayer.Builder(this).setMediaSourceFactory(new DefaultMediaSourceFactory(sources).setLoadErrorHandlingPolicy(policy)).build();
        screen.setVolume(0);
        screen.setTrackSelectionParameters(screen.getTrackSelectionParameters().buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_AUDIO,true).build());
        screen.addListener(new Player.Listener(){
            @Override public void onRenderedFirstFrame(){if(!visualId.isEmpty()){videoReady=true;changed();}}
            @Override public void onVideoSizeChanged(VideoSize size){
                if(size.height>0){aspect=size.width*size.pixelWidthHeightRatio/size.height;changed();}
            }
            @Override public void onPlayerError(PlaybackException e){
                if(visualId.isEmpty())return;
                if(!alternate){loadVisual(true);return;}
                toggleVideo(false);notifyUi("Vídeo no disponible. La canción sigue sonando.");
            }
        });
        player=new ExoPlayer.Builder(this,renderers).setLoadControl(load).setBandwidthMeter(bandwidth)
            .setMediaSourceFactory(new DefaultMediaSourceFactory(sources).setLoadErrorHandlingPolicy(policy))
            .setAudioAttributes(AudioAttributes.DEFAULT,true).setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL).build();
        mix=new Mixer(this);
        player.setSkipSilenceEnabled(prefs.getBoolean("skipSilence",false));
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        session=new MediaLibrarySession.Builder(this,player,browser).setSessionActivity(open).build();
        addSession(session);
        try{
            JSONArray list=new JSONArray(prefs.getString("queue","[]"));
            if(list.length()>0) set(list,prefs.getInt("idx",0),prefs.getLong("ms",0),false);
            player.setRepeatMode(prefs.getInt("repeat",0));
            player.setShuffleModeEnabled(prefs.getBoolean("shuffle",false));
            player.setPlaybackSpeed(prefs.getFloat("speed",1));
        }catch(Exception ignored){}
        player.addListener(this);
        onAudioSessionIdChanged(player.getAudioSessionId());
        main.postDelayed(savePoint,5000);
    }
    @Override public IBinder onBind(Intent intent) {
        return "nyx.local".equals(intent.getAction())?link:super.onBind(intent);
    }
    @Override public MediaLibrarySession onGetSession(MediaSession.ControllerInfo controller){return session;}
    static synchronized String widgetKey(Context c){
        var config=c.getSharedPreferences("widget",0);
        String key=config.getString("key",null);
        if(key==null){key=UUID.randomUUID().toString();config.edit().putString("key",key).apply();}
        return key;
    }
    @Override public int onStartCommand(Intent i,int flags,int startId){
        if(i!=null && "nyx.control".equals(i.getAction())){
            if(!widgetKey(this).equals(i.getStringExtra("key")))return START_NOT_STICKY;
            try{command(i.getStringExtra("cmd"),new JSONObject());}catch(Exception ignored){}
            if(!player.getPlayWhenReady()) stopSelf(startId);
            return START_NOT_STICKY;
        }
        return super.onStartCommand(i,flags,startId);
    }
    MediaItem item(JSONObject song, boolean asVideo) throws Exception {
        song=Titles.clean(song);
        String id=song.getString("id");
        Uri address=new Uri.Builder().scheme("nyx").authority(asVideo?"video":"audio").appendQueryParameter("id",id).build();
        MediaMetadata.Builder meta=new MediaMetadata.Builder().setTitle(song.getString("title")).setArtist(song.optString("artist"))
            .setAlbumTitle(song.optString("album","NyxBox")).setIsPlayable(true);
        String art=song.optString("cover");
        if(art.startsWith("https://")) meta.setArtworkUri(Uri.parse(art));
        if(vault.art(id).isFile()) meta.setArtworkUri(Uri.fromFile(vault.art(id)));
        return new MediaItem.Builder().setUri(address).setMediaId(id).setTag(song.toString()).setMediaMetadata(meta.build()).build();
    }
    void set(JSONArray list,int idx,long pos,boolean play) throws Exception {
        set(list,idx,pos,play,false);
    }
    void set(JSONArray list,int idx,long pos,boolean play,boolean visual) throws Exception {
        if(radio.active)radio.stop();
        List<MediaItem> tracks=new ArrayList<>();
        int adjusted=idx;
        for(int i=0;i<list.length();i++){
            JSONObject song=list.getJSONObject(i);
            if(song.optString("id").startsWith("demo:")){
                if(i<idx)adjusted--;else if(i==idx)pos=0;
                continue;
            }
            tracks.add(item(song,false));
        }
        idx=adjusted;
        if(list.length()!=tracks.size()){
            JSONArray kept=new JSONArray();
            for(MediaItem m:tracks)kept.put(new JSONObject((String)m.localConfiguration.tag));
            prefs.edit().putString("queue",kept.toString()).putInt("idx",Math.max(0,idx)).putLong("ms",pos).apply();
        }
        if(tracks.isEmpty()) return;
        error="";cancelRecovery();
        openedQuality.evictAll();
        player.setMediaItems(tracks,Math.max(0,Math.min(idx,tracks.size()-1)),pos);
        if(play){player.prepare(); player.play();}
        toggleVideo(visual);
    }
    JSONObject at(int i) throws Exception {
        return new JSONObject((String)player.getMediaItemAt(i).localConfiguration.tag);
    }
    JSONArray queue(){
        JSONArray a=new JSONArray();
        try{for(int i=0;i<player.getMediaItemCount();i++)a.put(at(i));}catch(Exception ignored){}
        return a;
    }
    String current(){return player.getCurrentMediaItem()==null?"":player.getCurrentMediaItem().mediaId;}
    void save(boolean list){
        var edit=prefs.edit().putInt("idx",player.getCurrentMediaItemIndex()).putLong("ms",player.getCurrentPosition())
            .putBoolean("shuffle",player.getShuffleModeEnabled()).putInt("repeat",player.getRepeatMode())
            .putFloat("speed",player.getPlaybackParameters().speed).putBoolean("low",low).putBoolean("automatic",automatic).putBoolean("mobileWarm",mobileWarm);
        if(list)edit.putString("queue",queue().toString());
        edit.apply();
    }
    void count(){
        try{
            String month=new java.text.SimpleDateFormat("yyyy-MM",Locale.ROOT).format(new Date());
            String key="stats-"+month;
            JSONObject stats=new JSONObject(prefs.getString(key,"{}"));
            String id=current();
            JSONObject song=stats.optJSONObject(id);
            if(song==null) song=at(player.getCurrentMediaItemIndex());
            song.put("seconds",song.optInt("seconds")+5).put("last",System.currentTimeMillis());
            stats.put(id,song);
            prefs.edit().putString(key,stats.toString()).apply();
        }catch(Exception ignored){}
    }
    JSONObject stats() throws Exception {
        JSONObject o=new JSONObject();
        for(var e:prefs.getAll().entrySet()) if(e.getKey().startsWith("stats-"))
        {
            JSONObject month=new JSONObject((String)e.getValue());
            for(int i=0;i<3;i++)month.remove("demo:"+i);
            o.put(e.getKey().substring(6),month);
        }
        return o;
    }
    JSONObject state(int seen) throws Exception {
        JSONObject o=new JSONObject().put("cacheMB",disk.limit()).put("keepPast",disk.past).put("cacheBytes",disk.used()).put("mix",mix.state()).put("onAir",radio.onAir()).put("hibiCaption",radio.caption).put("bubble",bubble.enabled()).put("rev",rev).put("idx",player.getCurrentMediaItemIndex())
            .put("ms",player.getCurrentPosition()).put("dur",Math.max(0,player.getDuration()))
            .put("playing",player.isPlaying()).put("waiting",recovering || player.getPlaybackState()==Player.STATE_BUFFERING)
            .put("play",player.getPlayWhenReady() && player.getPlaybackState()!=Player.STATE_ENDED)
            .put("shuffle",player.getShuffleModeEnabled()).put("repeat",player.getRepeatMode())
            .put("speed",player.getPlaybackParameters().speed).put("low",low).put("automatic",automatic).put("mobileWarm",mobileWarm).put("sleep",endTrack?-1:sleepAt)
            .put("error",error).put("video",!visualId.isEmpty()).put("videoReady",videoReady).put("aspect",aspect).put("videoOffset",visualOffset).put("tint",art.tint).put("height",videoHeight)
            .put("skipSilence",player.getSkipSilenceEnabled());
        var f=player.getAudioFormat();
        if(f!=null) o.put("format",String.valueOf(f.sampleMimeType).replace("audio/","").toUpperCase(Locale.ROOT))
            .put("rate",f.bitrate).put("hz",f.sampleRate);
        if(seen!=rev)o.put("queue",queue());
        return o;
    }
    final CoverStore art=new CoverStore();
    void changed(){
        art.update(this);
        if(ui!=null) try{ui.event("state",state(rev));}catch(Exception ignored){}
        NowWidget.refresh(this,player);bubble.refresh();verses.refresh();
    }
    @Override public void onEvents(Player p,Player.Events events){
        if(!visualId.isEmpty()&&events.containsAny(Player.EVENT_IS_PLAYING_CHANGED,Player.EVENT_POSITION_DISCONTINUITY,Player.EVENT_PLAYBACK_PARAMETERS_CHANGED))syncScreen.run();
        if(events.containsAny(Player.EVENT_IS_PLAYING_CHANGED,Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,Player.EVENT_REPEAT_MODE_CHANGED,Player.EVENT_TIMELINE_CHANGED))scheduleWarm();
        if(events.contains(Player.EVENT_TIMELINE_CHANGED)){
            rev++;
            if(ui!=null)try{ui.event("state",state(-1));}catch(Exception ignored){}
        }
        if(events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION,Player.EVENT_IS_PLAYING_CHANGED,Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_PLAYBACK_STATE_CHANGED,Player.EVENT_PLAY_WHEN_READY_CHANGED,Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                Player.EVENT_REPEAT_MODE_CHANGED,Player.EVENT_PLAYBACK_PARAMETERS_CHANGED)){
            save(events.contains(Player.EVENT_TIMELINE_CHANGED));changed();
        }
    }
    @Override public void onMediaItemTransition(MediaItem i,int reason){
        if(i!=null)try{repairCover(at(player.getCurrentMediaItemIndex()));}catch(Exception ignored){}
        if(!visualTrack.isEmpty()&&!current().equals(visualTrack))toggleVideo(false);
        cancelRecovery();
        error="";
        if(endTrack && (reason==Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason==Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)){
            endTrack=false;player.pause();
        }
    }
    @Override public void onPlaybackStateChanged(int state){
        main.removeCallbacks(watchdog);
        if(player.getPlayWhenReady()&&state!=Player.STATE_ENDED)main.postDelayed(watchdog,2000);
        if(state==Player.STATE_ENDED)endTrack=false;
        if(state==Player.STATE_READY){error="";recovering=false;}
    }
    @Override public void onPlayerError(PlaybackException e){recoverSource(false);}
    void recoverSource(boolean stalled){
        String id=current();
        if(recovering)return;
        if(id.startsWith("https://")&&player.getPlayWhenReady()&&!connected()&&!vault.audio(id).isFile()&&failures>=1){
            waitingNetwork=recovering=true;
            monitor.reset();
            if(stalled)player.stop();
            main.postDelayed(reconnect,2000);changed();return;
        }
        if(id.startsWith("https://") && player.getPlayWhenReady() && failures<3 && !vault.audio(id).isFile()){
            int attempt=++failures;
            Boolean used=openedQuality.remove(id);
            boolean previousEco=used!=null?used:economy();
            if(stalled||attempt>1)cautiousUntil=SystemClock.elapsedRealtime()+120000;
            Catalog.recover(id,previousEco,attempt);
            long pos=Math.max(0,player.getCurrentPosition());
            int ticket=++generation;
            recovering=true;
            monitor.reset();
            if(stalled)player.stop();
            main.postDelayed(()->{
                if(ticket!=generation || !current().equals(id) || !player.getPlayWhenReady())return;
                recovering=false;
                player.seekTo(Math.max(0,pos-(stalled?450:150)));
                player.prepare();
            },attempt==1?350:1100);
            changed();return;
        }
        cancelRecovery();Catalog.invalidate(id);openedQuality.remove(id);
        error="No pudimos continuar. Comprueba tu conexión y vuelve a intentar.";
        player.pause();notifyUi(error);changed();
    }
    void notifyUi(String msg){if(ui!=null)ui.event("toast",msg);}
    float aspect=16f/9;
    void toggleVideo(boolean yes){
        if(yes)radio.silence();
        if(yes){watch(current());return;}
        main.removeCallbacks(syncScreen);
        visualTrack=visualId="";videoReady=false;
        screen.stop();screen.clearMediaItems();changed();
    }
    void watchLocal(Uri uri){
        if(current().isEmpty()||uri==null||!"content".equals(uri.getScheme()))return;
        visualId=uri.toString();visualTrack=current();visualOffset=0;
        alternate=true;videoReady=false;aspect=16f/9;
        screen.setMediaItem(MediaItem.fromUri(uri),player.getCurrentPosition());
        screen.prepare();syncScreen.run();changed();
    }
    void watch(String url){
        if(current().isEmpty()||!Catalog.supported(url))return;
        visualId=url;visualTrack=current();visualOffset=0;
        loadVisual(false);
    }
    private void loadVisual(boolean mux){
        alternate=mux;videoReady=false;aspect=16f/9;
        Uri uri=new Uri.Builder().scheme("nyx").authority(mux?"mux":"video").appendQueryParameter("id",visualId).build();
        screen.setMediaItem(MediaItem.fromUri(uri),Math.max(0,player.getCurrentPosition()+visualOffset));
        screen.prepare();syncScreen.run();changed();
    }
    void play(){
        cancelRecovery();error="";
        if(player.getPlaybackState()==Player.STATE_ENDED)player.seekToDefaultPosition(0);
        if(player.getPlaybackState()==Player.STATE_IDLE)player.prepare();
        player.play();
    }
    void command(String cmd,JSONObject arg) throws Exception {
        int i=player.getCurrentMediaItemIndex(),n=player.getMediaItemCount(),j=arg.optInt("i");
        switch(cmd){
            case "verseMode" -> verses.mode();
            case "start" -> set(arg.getJSONArray("queue"),j,0,true,arg.optBoolean("video"));
            case "toggle" -> {if(player.getPlayWhenReady() && player.getPlaybackState()!=Player.STATE_ENDED)player.pause();else play();}
            case "next" -> {if(player.hasNextMediaItem())player.seekToNextMediaItem();else if(n>0)player.seekToDefaultPosition(0);play();}
            case "prev" -> {if(player.getCurrentPosition()>3500 || !player.hasPreviousMediaItem())player.seekTo(0);else player.seekToPreviousMediaItem();play();}
            case "seek" -> player.seekTo(Math.max(0,arg.getLong("ms")));
            case "skip" -> {if(j>=0 && j<n){player.seekToDefaultPosition(j);play();}}
            case "enqueue" -> player.addMediaItem(arg.optBoolean("next") && n>0?i+1:n,item(arg.getJSONObject("song"),false));
            case "remove" -> {if(j>=0 && j<n)player.removeMediaItem(j);}
            case "move" -> {int k=arg.getInt("to");if(j>=0 && j<n && k>=0 && k<n)player.moveMediaItem(j,k);}
            case "clear" -> {if(radio.active){radio.stop();n=player.getMediaItemCount();}if(n>0){player.removeMediaItems(i+1,n);player.removeMediaItems(0,i);}}
            case "shuffle" -> player.setShuffleModeEnabled(!player.getShuffleModeEnabled());
            case "repeat" -> player.setRepeatMode((player.getRepeatMode()+1)%3);
            case "video" -> toggleVideo(visualId.isEmpty());
            case "clip" -> {if(current().equals(arg.optString("track")))watch(arg.getString("url"));}
            case "offsetVideo" -> {visualOffset=Math.max(-60000,Math.min(60000,visualOffset+j));syncScreen.run();changed();}
            case "height" -> {
                videoHeight=j==360||j==1080?j:720;
                prefs.edit().putInt("height",videoHeight).apply();
                if(!visualId.isEmpty()&&!visualId.startsWith("content:"))loadVisual(false);
            }
            case "silence" -> {
                player.setSkipSilenceEnabled(!player.getSkipSilenceEnabled());
                prefs.edit().putBoolean("skipSilence",player.getSkipSilenceEnabled()).apply();
            }
            case "speed" -> player.setPlaybackSpeed((float)Math.min(2,Math.max(.5,arg.getDouble("value"))));
            case "voiceIndex" -> {
                String source=arg.optString("src");
                if(source.matches("yt|sc|bc|local")&&arg.optJSONArray("likes")!=null)
                    prefs.edit().putString("voiceSource",source).putString("voiceLikes",arg.getJSONArray("likes").toString()).apply();
            }
            case "cacheSettings" -> {
                disk.configure(arg.optInt("past",disk.past),arg.optInt("size",disk.limit()));
                scheduleWarm();changed();
            }
            case "clearCache" -> {
                cancelWarm();
                prefetch.execute(()->{
                    disk.trim(true);
                    main.post(()->{if(!prefetch.isShutdown()){notifyUi("Caché de reproducción vaciada");changed();}});
                });
            }
            case "mix" -> mix.update(arg);
            case "low" -> {low=!low;scheduleWarm();save(false);}
            case "quality" -> {
                String mode=arg.optString("mode","auto");
                low=mode.equals("low");automatic=mode.equals("auto");scheduleWarm();save(false);
            }
            case "mobileWarm" -> {mobileWarm=!mobileWarm;scheduleWarm();}
            case "sleep" -> {
                main.removeCallbacks(sleep); endTrack=j<0; sleepAt=j>0?System.currentTimeMillis()+j*60000L:0;
                if(j>0) main.postDelayed(sleep,j*60000L);
            }
            case "eq" -> {prefs.edit().putString("fx",arg.toString()).apply();applyEffects();}
            case "download" -> download(arg.getJSONObject("song"));
        }
        save(false);changed();
    }
    void transferEvent(JSONObject song,long bytes,long total,String status){
        if(ui==null)return;
        try{ui.event("transfer",new JSONObject().put("song",song).put("bytes",bytes).put("total",total)
            .put("status",status).put("left",pending.size()));}catch(Exception ignored){}
    }
    void download(JSONObject song) throws Exception {
        String id=song.getString("id");
        if(!pending.add(id)){notifyUi("Esta canción ya está en la cola");return;}
        transferEvent(song,0,-1,"queued");
        downloads.execute(()->{
            boolean ok;
            main.post(()->transferEvent(song,0,-1,"active"));
            try{
                vault.download(song,low,(bytes,total)->main.post(()->transferEvent(song,bytes,total,total==-2?"retry":"active")));
                ok=true;
            }catch(Exception|LinkageError e){ok=false;}
            pending.remove(id);
            final boolean saved=ok;
            main.post(()->{
                transferEvent(song,song.optLong("bytes"),-1,saved?"done":"failed");
                if(saved){repairCover(song);if(ui!=null)ui.event("library",vault.library());}
            });
        });
    }
    @Override public void onAudioSessionIdChanged(int id){
        if(id==effectSession)return;
        releaseFx();effectSession=id;
        if(id<=0)return;
        try{eq=new Equalizer(0,id);}catch(Exception ignored){}
        try{bass=new BassBoost(0,id);}catch(Exception ignored){}
        try{surround=new Virtualizer(0,id);}catch(Exception ignored){}
        applyEffects();
    }
    void applyEffects(){
        try{
            JSONObject fx=new JSONObject(prefs.getString("fx","{}"));
            JSONArray bands=fx.optJSONArray("bands");
            if(eq!=null && bands!=null){
                short[] limit=eq.getBandLevelRange();
                for(short i=0;i<eq.getNumberOfBands();i++){
                    int level=bands.optInt(Math.round(4f*i/Math.max(1,eq.getNumberOfBands()-1)))*100;
                    eq.setBandLevel(i,(short)Math.max(limit[0],Math.min(level,limit[1])));
                }
                eq.setEnabled(fx.optBoolean("on"));
            }
            if(bass!=null){bass.setStrength((short)fx.optInt("bass"));bass.setEnabled(fx.optBoolean("on") && fx.optInt("bass")>0);}
            if(surround!=null){surround.setStrength((short)fx.optInt("space"));surround.setEnabled(fx.optBoolean("on") && fx.optInt("space")>0);}
        }catch(Exception ignored){}
    }
    void releaseFx(){
        for(AudioEffect effect:new AudioEffect[]{eq,bass,surround})if(effect!=null)effect.release();
        eq=null;bass=null;surround=null;
    }
    @Override public void onDestroy(){
        radio.release();cancelRecovery();warmGeneration++;
        CacheWriter task=writer;if(task!=null)task.cancel();prefetch.shutdownNow();
        main.removeCallbacksAndMessages(null);downloads.shutdownNow();save(true);
        browser.close();bubble.close();verses.stop();art.stop();screen.release();releaseFx();player.removeListener(this);session.release();player.release();super.onDestroy();
    }
}
