package io.github.boxhibi.nyxbox;

import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** One radio per playback service. No Activity, microphone or WebView is retained. */
final class HibiRadio implements Player.Listener {
    final Deck deck;
    private final ExecutorService prepare=Executors.newSingleThreadExecutor();
    private final ExecutorService engine=Executors.newSingleThreadExecutor();
    private final ExecutorService discovery=Executors.newSingleThreadExecutor();
    private final ArrayDeque<JSONObject> pool=new ArrayDeque<>();
    private final Set<String> seen=new HashSet<>(),keys=new HashSet<>();
    private final Map<String,JSONObject> context=new HashMap<>();
    private volatile int generation;
    private int block,played,turn;
    private boolean fetching,interlude,ducked,first,explicit,restoreShuffle,quiet;
    private int restoreRepeat;
    private Future<?> work;
    private MediaPlayer voice;
    private JSONObject prefs;
    String caption="";
    boolean active;
    private boolean retuning;
    boolean onAir(){return active||retuning;}
    HibiRadio(Deck d){deck=d;}
    private Player player(){return deck.player;}
    private void emit(){
        if(deck.ui!=null)try{deck.ui.event("hibiAir",new JSONObject().put("active",onAir()).put("caption",caption));}catch(Exception ignored){}
    }
    void configure(JSONObject settings){
        if(!active)return;
        try{for(String key:new String[]{"speaker","mood","breaks","djLang"})if(settings.has(key))prefs.put(key,settings.get(key));}
        catch(Exception ignored){}
        scheduleMiddle();
    }
    void begin(JSONObject args,JSONObject pick,boolean request)throws Exception{
        retuning=active;
        try{tune(args,pick,request);}
        finally{retuning=false;emit();deck.changed();}
    }
    private void tune(JSONObject args,JSONObject pick,boolean request)throws Exception{
        stop();
        prefs=new JSONObject();
        for(String key:new String[]{"name","speaker","mood","breaks","djLang","online","provider","reason"})if(args.has(key))prefs.put(key,args.get(key));
        prefs.put("mood","up").put("speaker","pulso");
        first=true;explicit=request;played=0;
        turn=deck.getSharedPreferences("hibi",0).getInt("radioTurn",0);
        JSONArray cues=args.optJSONArray("cues");
        if(cues!=null)for(int i=0;i<cues.length();i++){
            JSONObject cue=cues.optJSONObject(i);
            if(cue!=null)context.put(cue.optString("id"),cue);
        }
        String currentId=deck.current();
        if(!reserve(pick))throw new IllegalArgumentException("Pista no válida");
        if(!currentId.isEmpty())seen.add(currentId);
        offer(args.optJSONArray("matches"));
        offer(args.optJSONArray("songs"));
        Player p=player();
        int pos=p.getMediaItemCount()==0?0:p.getCurrentMediaItemIndex()+1;
        MediaItem selected=deck.item(pick,false);
        restoreShuffle=p.getShuffleModeEnabled();restoreRepeat=p.getRepeatMode();
        if(restoreShuffle)p.setShuffleModeEnabled(false);
        if(restoreRepeat!=Player.REPEAT_MODE_OFF)p.setRepeatMode(Player.REPEAT_MODE_OFF);
        p.addMediaItem(pos,selected);
        p.seekToDefaultPosition(pos);
        deck.play();
        active=true;p.addListener(this);
        enter();
    }
    private boolean reserve(JSONObject t){
        if(t==null||!"song".equals(t.optString("kind")))return false;
        String id=t.optString("id");
        if(!id.startsWith("content://")&&!Catalog.supported(id))return false;
        String key=HibiWords.clean(t.optString("title"))+"|"+HibiWords.clean(t.optString("artist"));
        if(seen.contains(id)||(!key.equals("|")&&keys.contains(key)))return false;
        seen.add(id);keys.add(key);return true;
    }
    private void offer(JSONArray songs){
        if(songs==null)return;
        for(int i=0;i<songs.length()&&pool.size()<50;i++){
            JSONObject t=songs.optJSONObject(i);if(reserve(t))pool.add(t);
        }
    }
    private void fill(){
        if(!active)return;
        Player p=player();
        int next=p.getCurrentMediaItemIndex()+1;
        int end=next;
        while(own(end))end++;
        List<MediaItem> batch=new ArrayList<>();
        while(!pool.isEmpty()&&end-next+batch.size()<4){
            JSONObject song=pool.remove();
            try{
                MediaItem item=deck.item(song,false);
                batch.add(item);inserted.add(item);
            }catch(Exception ignored){}
        }
        if(!batch.isEmpty())p.addMediaItems(end,batch);
        if(!pool.isEmpty()||fetching||end-next+batch.size()>2||!prefs.optBoolean("online")||
            !"yt".equals(prefs.optString("provider","yt")))return;
        String id=deck.current();
        if(!id.startsWith("https://"))return;
        String video=Uri.parse(id).getQueryParameter("v");
        if(video==null||!video.matches("[a-zA-Z0-9_-]{11}")||seen.size()>180)return;
        fetching=true;int stamp=block;
        discovery.execute(()->{
            JSONArray results=new JSONArray();
            try{results=MusicFeed.radio(video);}catch(Exception|LinkageError ignored){}
            JSONArray out=results;
            deck.main.post(()->{
                if(stamp!=block||!active)return;
                offer(out);
                if(!pool.isEmpty())fill();
                fetching=false;
            });
        });
    }
    // Only the copies queued by this radio instance are removed when it is switched off.
    void stop(){
        block++;fetching=false;
        cut();
        if(active){
            active=false;Player p=player();p.removeListener(this);
            if(restoreShuffle&&!p.getShuffleModeEnabled())p.setShuffleModeEnabled(true);
            if(restoreRepeat!=Player.REPEAT_MODE_OFF&&p.getRepeatMode()==Player.REPEAT_MODE_OFF)p.setRepeatMode(restoreRepeat);
            for(int i=p.getMediaItemCount()-1;i>p.getCurrentMediaItemIndex();i--){
                if(own(i))p.removeMediaItem(i);
            }
        }
        ready=null;prefs=null;pool.clear();context.clear();seen.clear();keys.clear();inserted.clear();waiting=false;emit();
    }
    private boolean own(int i){
        return i>=0&&i<player().getMediaItemCount()&&inserted.contains(player().getMediaItemAt(i));
    }
    private final Set<MediaItem> inserted=Collections.newSetFromMap(new IdentityHashMap<>());
    void release(){stop();prepare.shutdownNow();engine.shutdownNow();discovery.shutdownNow();}
    private void enter(){
        if(!active)return;
        cut();played++;interlude=false;
        fill();
        if(player().isPlaying())intro();
        else waiting=true;
        emit();
    }
    private boolean waiting;
    @Override public void onMediaItemTransition(MediaItem item,int reason){
        if(!active)return;
        if(item==null||reason==Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED){stop();return;}
        if(reason==Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT){cut();scheduleMiddle();return;}
        if(!own(player().getCurrentMediaItemIndex())){stop();return;}
        enter();
    }
    @Override public void onPositionDiscontinuity(Player.PositionInfo from,Player.PositionInfo to,int reason){
        if(reason==Player.DISCONTINUITY_REASON_SEEK&&from.mediaItemIndex==to.mediaItemIndex){cut();waiting=false;scheduleMiddle();}
    }
    @Override public void onIsPlayingChanged(boolean on){
        if(!active)return;
        if(!on){cut();if(player().getPlaybackState()==Player.STATE_ENDED)stop();}
        else if(waiting)intro();
        else scheduleMiddle();
    }
    @Override public void onPlaybackParametersChanged(androidx.media3.common.PlaybackParameters params){
        if(active)scheduleMiddle();
    }
    @Override public void onRepeatModeChanged(int repeat){
        if(active)scheduleMiddle();
    }
    private void intro(){
        waiting=false;
        if(!active||quiet||!player().isPlaying()||deck.videoOpen())return;
        try{
            JSONObject song=deck.at(player().getCurrentMediaItemIndex());
            JSONObject cue=context.getOrDefault(deck.current(),new JSONObject());
            String by=song.optString("artist"),title=Titles.compact(song.optString("title"),by);
            String mood="up";
            HibiVoice line=first?HibiVoice.introduce(prefs.optString("name"),mood,explicit?"request":cue.optString("reason",prefs.optString("reason")),Calendar.getInstance().get(Calendar.HOUR_OF_DAY),turn,title,by,cue.optString("previous"),!explicit):
                HibiVoice.onAir(title,by,mood,turn,false);
            String group=first?(explicit?"request":"start"):"next";
            first=false;
            talk(line,false,group);scheduleMiddle();
        }catch(Exception ignored){}
    }
    private HibiClips ready;
    private String preparedId="";
    private final Runnable warm=this::warmNext;
    private void warmNext(){
        Player p=player();
        if(!active||quiet||deck.low||deck.getSystemService(android.app.ActivityManager.class).isLowRamDevice()||!p.isPlaying()||!"es".equals(prefs.optString("djLang","es"))||played%3!=1)return;
        int next=p.getNextMediaItemIndex();
        if(!own(next)||p.getDuration()-p.getCurrentPosition()<25000)return;
        try{
            JSONObject song=deck.at(next);
            String id=p.getMediaItemAt(next).mediaId;
            if(id.equals(preparedId))return;
            preparedId=id;ready=null;
            int stamp=block;
            HibiVoice line=HibiVoice.onAir(song.optString("title"),song.optString("artist"),"up",turn,false);
            prepare.execute(()->{
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
                try{
                    File file=Dora.synthesize(deck,line,"pulso");
                    deck.main.post(()->{
                        if(active&&stamp==block&&id.equals(preparedId))ready=new HibiClips(file,line.caption);
                    });
                }catch(Exception|LinkageError ignored){}
            });
        }catch(Exception ignored){}
    }
    // Fade down on the real playback clock. Seeking, pausing or cancelling restores the user's level.
    private boolean fading;
    private final Runnable blend=this::mix;
    private void resetBlend(){
        deck.main.removeCallbacks(blend);
        if(fading){deck.mix.finish(1);fading=false;}
    }
    private void mix(){
        Player p=player();
        if(!active||quiet||!p.isPlaying()||p.getRepeatMode()==Player.REPEAT_MODE_ONE||video()||p.getDuration()<=0||!own(p.getNextMediaItemIndex())){resetBlend();return;}
        long left=(long)((p.getDuration()-p.getCurrentPosition())/Math.max(.3f,p.getPlaybackParameters().speed));
        if(left>1400){resetBlend();deck.main.postDelayed(blend,left-1400);return;}
        if(!ducked&&left>0){
            fading=true;
            deck.mix.finish((.10f+.90f*(float)Math.sin(Math.PI*left/2800.)));
        }
        if(left>0)deck.main.postDelayed(blend,50);
    }
    private void scheduleMiddle(){
        deck.main.removeCallbacks(warm);resetBlend();
        if(active&&!quiet&&player().isPlaying()){
            deck.main.postDelayed(warm,9000);
            mix();
        }
        deck.main.removeCallbacks(middle);
        if(!active||quiet||played%3!=2||interlude||!prefs.optBoolean("breaks",true)||!player().isPlaying())return;
        long length=player().getDuration();
        if(length<105000)return;
        long left=length/2-player().getCurrentPosition();
        if(left>3000)deck.main.postDelayed(middle,(long)(left/Math.max(.3f,player().getPlaybackParameters().speed)));
    }
    private final Runnable middle=this::halfway;
    private void halfway(){
        if(!active||quiet||interlude||!player().isPlaying()||video()||voice!=null)return;
        long position=player().getCurrentPosition(),length=player().getDuration();
        if(position<35000||length-position<32000)return;
        interlude=true;
        try{
            JSONObject song=deck.at(player().getCurrentMediaItemIndex());
            talk(HibiVoice.onAir(song.optString("title"),song.optString("artist"),prefs.optString("mood"),turn,true),true,"mid");
        }catch(Exception ignored){}
    }
    private boolean video(){return deck.videoOpen();}
    void quiet(boolean value){
        quiet=value;
        if(value)cut();else if(active)scheduleMiddle();
    }
    private void cut(){
        deck.main.removeCallbacks(warm);resetBlend();
        deck.main.removeCallbacks(middle);silence();
    }
    void silence(){
        generation++;
        if(work!=null){work.cancel(true);work=null;}
        if(voice!=null){deck.mix.detach(voice);voice.release();voice=null;}
        if(ducked){deck.mix.speech(1);ducked=false;}
        if(!caption.isEmpty()){caption="";emit();}
    }
    private boolean canSpeak(int ticket,boolean midway){
        return ticket==generation&&active&&!quiet&&player().isPlaying()&&!deck.videoOpen()&&
            (midway?player().getDuration()-player().getCurrentPosition()>22000:player().getCurrentPosition()<13500);
    }
    private void talk(HibiVoice line,boolean midway,String group){
        silence();
        int ticket=generation;
        turn=(turn+1)%120;deck.getSharedPreferences("hibi",0).edit().putInt("radioTurn",turn).apply();
        String lang=prefs.optString("djLang","es");
        HibiClips prepared=group.equals("next")&&"es".equals(lang)&&ready!=null&&ready.file.isFile()&&
            player().getCurrentMediaItem()!=null&&player().getCurrentMediaItem().mediaId.equals(preparedId)?ready:null;
        if(!midway){ready=null;preparedId="";}
        work=engine.submit(()->{
            try{
                HibiClips clip=prepared;
                if(clip==null)try{clip=HibiClips.take(deck,lang,group);}
                catch(Exception missing){
                    if("en".equals(lang))return;
                    clip=new HibiClips(Dora.synthesize(deck,line,"pulso"),line.caption);
                }
                HibiClips chosen=clip;
                deck.main.post(()->{
                    if(!canSpeak(ticket,midway))return;
                    try{
                        MediaPlayer out=new MediaPlayer();voice=out;
                        out.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
                        chosen.attach(deck,out);
                        out.setOnErrorListener((v,w,e)->{if(ticket==generation)silence();return true;});
                        out.setOnCompletionListener(v->{
                            if(ticket!=generation)return;
                            deck.mix.detach(v);v.release();voice=null;caption="";emit();
                            ramp(ticket,0,1,0,540);
                            deck.main.postDelayed(()->{if(ticket==generation)silence();},560);
                        });
                        out.setOnPreparedListener(v->{
                            if(ticket!=generation)return;
                            if(!canSpeak(ticket,midway)){silence();return;}
                            try{
                                int duration=v.getDuration();
                                ducked=true;
                                deck.mix.attach(v);
                                ramp(ticket,1,0,0,285);
                                deck.main.postDelayed(()->{
                                    if(ticket!=generation)return;
                                    if(!canSpeak(ticket,midway)){silence();return;}
                                    try{v.start();caption=chosen.caption;emit();}
                                    catch(RuntimeException failed){silence();}
                                },300);
                                
                                deck.main.postDelayed(()->{if(ticket==generation)silence();},duration+1800);
                            }catch(RuntimeException err){silence();}
                        });
                        out.prepareAsync();
                    }catch(Exception err){silence();}
                });
            }catch(Exception|LinkageError e){android.util.Log.w("Hibi","Se omitió la locución",e);}
        });
    }
    private void ramp(int ticket,float a,float b,int delay,int duration){
        for(int i=1;i<=12;i++){
            float value=a+(b-a)*(float)(.5-.5*Math.cos(Math.PI*i/12));
            deck.main.postDelayed(()->{if(generation==ticket&&ducked)deck.mix.speech(value);},delay+i*duration/12);
        }
    }
}
