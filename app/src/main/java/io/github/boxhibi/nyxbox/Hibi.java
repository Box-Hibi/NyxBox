package io.github.boxhibi.nyxbox;

import android.content.res.AssetManager;
import android.media.MediaPlayer;
import android.media.AudioAttributes;
import android.os.*;
import androidx.media3.common.Player;
import androidx.media3.common.MediaItem;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

final class Hibi {
    final MainActivity host;
    final ExecutorService engine=Executors.newSingleThreadExecutor();
    MediaPlayer voice;
    volatile int generation;
    boolean lowered;
    Hibi(MainActivity h){host=h;}
    static native String infer(AssetManager assets,String tools,String query);
    static JSONObject interpret(AssetManager assets,String query)throws Exception{
        System.loadLibrary("hibi");
        String response=infer(assets,Dora.read(assets,"tools.json"),query);
        if(response==null)return null;
        JSONObject result=new JSONObject(response);
        JSONArray calls=result.optJSONArray("function_calls");
        if(!result.optBoolean("success")||calls==null||calls.length()!=1)return null;
        if(result.optJSONObject("validation")!=null&&result.getJSONObject("validation").optBoolean("negation"))return null;
        return calls.getJSONObject(0);
    }
    private Player watched;
    private Mixer ducked;
    private boolean speaking;
    private Future<?> search;
    private final Player.Listener interrupt=new Player.Listener(){
        @Override public void onPlayWhenReadyChanged(boolean play,int reason){if(!play)finish();}
        @Override public void onMediaItemTransition(MediaItem item,int reason){finish();}
        @Override public void onPositionDiscontinuity(Player.PositionInfo from,Player.PositionInfo to,int reason){
            if(reason==Player.DISCONTINUITY_REASON_SEEK)finish();
        }
    };
    void lowerVolume(float level){
        restoreVolume();
        if(host.deck==null)return;
        ducked=host.deck.mix;lowered=true;
        ducked.capture(level);
    }
    void restoreVolume(){
        if(lowered&&ducked!=null)ducked.capture(1);
        lowered=false;ducked=null;
    }
    void finish(){
        ++generation;speaking=false;
        if(search!=null){search.cancel(true);search=null;}
        if(watched!=null){watched.removeListener(interrupt);watched=null;}
        if(voice!=null){if(host.deck!=null)host.deck.mix.detach(voice);voice.release();voice=null;}
        restoreVolume();
        if(previewing&&host.deck!=null)host.deck.radio.quiet(false);
        previewing=false;
    }
    private boolean previewing;
    void stop(){finish();engine.shutdownNow();}
    void stopRadio(){if(host.deck!=null)host.deck.radio.stop();}
    void status(String value){host.event("hibiStatus",value);}
    private boolean valid(int ticket){return ticket==generation&&host.deck!=null&&!host.isDestroyed();}
    private void done(String message){finish();status(message);}
    void request(JSONObject args){
        finish();
        if(host.deck==null||!host.visible)return;
        host.deck.radio.silence();
        int ticket=generation;
        String query=args.optString("query").trim();
        if(query.length()>240){status("Prueba una petición más corta.");return;}
        if(HibiWords.negative(query)){status("De acuerdo, dejo la música como está.");return;}
        watched=host.deck.player;watched.addListener(interrupt);
        if(query.isEmpty()){recommend(args,ticket);return;}
        String known=HibiWords.shortcut(query),title=HibiWords.literal(query);
        if(!known.isEmpty()){command(known,null,args,ticket);return;}
        String theme=HibiWords.theme(query);
        if(!theme.isEmpty()){themed(args,theme,ticket);return;}
        if(!title.isEmpty()){find(args,title,ticket);return;}
        status("Interpretando tu petición…");
        engine.execute(()->{
            JSONObject call=null;
            try{call=interpret(host.getAssets(),query);}catch(Exception|LinkageError ignored){}
            JSONObject choice=call;
            host.main.post(()->{
                if(!valid(ticket))return;
                if(choice==null){done("Prueba con «Pon» y el nombre de una canción.");return;}
                command(choice.optString("name"),choice.optJSONObject("arguments"),args,ticket);
            });
        });
    }
    private void command(String name,JSONObject input,JSONObject args,int ticket){
        try{
            Deck d=host.deck;
            switch(name){
                case "recommend_song" -> {
                    if(!"recommend_song".equals(HibiWords.shortcut(args.optString("query")))){done("Dime el título o el artista.");return;}
                    recommend(args,ticket);return;
                }
                case "play_song" -> {find(args,input.getString("query"),ticket);return;}
                case "pause_music" -> d.player.pause();
                case "resume_music" -> d.play();
                case "next_song" -> d.command("next",new JSONObject());
                case "previous_song" -> d.command("prev",new JSONObject());
                case "seek_seconds" -> {
                    long seconds=input.getLong("seconds");
                    if(seconds<0||seconds>86400||seconds*1000>d.player.getDuration())throw new IllegalArgumentException();
                    d.command("seek",new JSONObject().put("ms",seconds*1000));
                }
                default -> {done("No entendí la orden. Prueba con «Siguiente canción».");return;}
            }
            done("Listo");
        }catch(Exception e){done("No pude aplicar esa orden.");}
    }
    static JSONObject match(JSONArray songs,String query,boolean online){
        if(songs==null)return null;
        int best=0;JSONObject result=null;
        for(int i=0;i<songs.length();i++){
            JSONObject song=songs.optJSONObject(i);
            if(song==null||!"song".equals(song.optString("kind")))continue;
            String id=song.optString("id");
            if(!Catalog.supported(id)&&!(id.startsWith("content://")&&!online))continue;
            int score=HibiWords.score(query,song.optString("title"),song.optString("artist"));
            if(score>best){result=song;best=score;if(score==120)break;}
        }
        return result;
    }
    static JSONArray choices(String query,boolean artistsOnly,String current,JSONArray... groups){
        Map<String,JSONObject> byId=new LinkedHashMap<>();
        Map<String,Integer> weights=new HashMap<>();
        for(JSONArray group:groups)if(group!=null)for(int i=0;i<group.length();i++){
            JSONObject t=group.optJSONObject(i);
            if(t==null||!"song".equals(t.optString("kind")))continue;
            String artist=t.optString("artist"),id=t.optString("id");
            if(!Catalog.supported(id)&&!id.startsWith("content://"))continue;
            boolean byArtist=HibiWords.artistIs(query,artist);
            if(artistsOnly&&!byArtist)continue;
            int score=HibiWords.score(query,t.optString("title"),artist);
            if(score==0)continue;
            if(byArtist&&id.equals(current))score-=5;
            byId.putIfAbsent(id,t);
            weights.put(id,score);
        }
        ArrayList<String> ids=new ArrayList<>(byId.keySet());
        ids.sort((a,b)->Integer.compare(weights.get(b),weights.get(a)));
        JSONArray out=new JSONArray();
        for(String id:ids)out.put(byId.get(id));
        return out;
    }
    private static Set<String> recent(JSONObject args){
        Set<String> ids=new HashSet<>();
        JSONArray list=args.optJSONArray("recent");
        if(list!=null)for(int i=0;i<list.length();i++)ids.add(list.optString(i));
        return ids;
    }
    private void themed(JSONObject args,String theme,int ticket){
        if(!args.optBoolean("online",true)||"local".equals(args.optString("provider"))){
            done("Necesito conexión para buscar esta mezcla. Puedes pedir una canción local.");return;
        }
        status("Preparando "+theme+"…");
        search=host.io.submit(()->{
            try{
                JSONArray tracks=Catalog.themed(theme);
                List<JSONObject> choices=new ArrayList<>();
                Set<String> old=recent(args);
                for(int i=0;i<tracks.length();i++){
                    JSONObject t=tracks.getJSONObject(i);
                    if(t.optString("kind").equals("song")&&!t.optString("id").equals(args.optString("current")))choices.add(t);
                }
                Collections.shuffle(choices);
                choices.sort(Comparator.comparing(t->old.contains(t.optString("id"))));
                if(choices.isEmpty())throw new IllegalArgumentException();
                JSONArray others=new JSONArray();
                for(int i=1;i<choices.size();i++)others.put(choices.get(i));
                args.put("songs",others).put("reason","discover");
                host.main.post(()->{if(valid(ticket))announce(args,choices.get(0),ticket,Cue.REQUEST);});
            }catch(Exception|LinkageError failed){
                host.main.post(()->{if(valid(ticket))done("No encontré una mezcla para eso. Prueba con otro estilo.");});
            }
        });
        host.main.postDelayed(()->{if(valid(ticket))done("La búsqueda tardó demasiado.");},17000);
    }
    private void find(JSONObject args,String needle,int ticket){
        String query=HibiWords.clean(needle);
        if(query.isEmpty()||query.length()>160){done("Dime el nombre de la canción.");return;}
        Deck d=host.deck;
        String src=args.optString("provider","yt");
        boolean catalog=args.optBoolean("online",true)&&!"local".equals(src);
        status("Buscando «"+query+"»…");
        search=host.io.submit(()->{
            try{
                JSONArray ranked=args.optJSONArray("songs");
                boolean onlyArtist=HibiWords.artistRequest(args.optString("query"))||HibiVoice.knownArtist(query);
                String previous=args.optString("current");
                JSONArray local=d.vault.library();
                JSONArray result=choices(query,onlyArtist,previous,ranked,local);
                if(catalog&&!Thread.currentThread().isInterrupted()&&(result.length()==0||
                    result.length()==1&&previous.equals(result.getJSONObject(0).optString("id"))&&
                        HibiWords.artistIs(query,result.getJSONObject(0).optString("artist")))){
                    try{result=choices(query,onlyArtist,previous,ranked,local,Catalog.search(query,src,"song"));}
                    catch(Exception ignored){}
                    if(result.length()==0&&src.equals("yt")&&!Thread.currentThread().isInterrupted())
                        result=choices(query,onlyArtist,previous,MusicFeed.songsFor(query));
                }
                if(result.length()>1&&HibiWords.artistIs(query,result.getJSONObject(0).optString("artist"))){
                    Set<String> heard=recent(args);
                    List<JSONObject> requested=new ArrayList<>();
                    for(int i=0;i<result.length();i++){
                        JSONObject x=result.getJSONObject(i);
                        if(HibiWords.artistIs(query,x.optString("artist")))requested.add(x);
                    }
                    Collections.shuffle(requested);
                    requested.sort(Comparator.comparingInt(t->t.optString("id").equals(previous)?2:heard.contains(t.optString("id"))?1:0));
                    result=new JSONArray();
                    for(JSONObject x:requested)result.put(x);
                }
                JSONObject track=result.optJSONObject(0);
                if(track!=null&&HibiWords.artistIs(query,track.optString("artist"))){
                    JSONArray more=new JSONArray();
                    for(int i=1;i<result.length()&&more.length()<3;i++){
                        JSONObject candidate=result.getJSONObject(i);
                        if(HibiWords.artistIs(query,candidate.optString("artist")))more.put(candidate);
                    }
                    args.put("matches",more);
                }
                host.main.post(()->{
                    if(!valid(ticket))return;
                    if(track==null){done(catalog?"No encontré esa canción. Prueba con el título y el artista.":"No la encontré en tu música disponible.");return;}
                    announce(args,track,ticket,Cue.REQUEST);
                });
            }catch(Exception|LinkageError e){
                host.main.post(()->{if(valid(ticket))done("No pude consultar el catálogo. Prueba de nuevo.");});
            }
        });
        host.main.postDelayed(()->{if(valid(ticket))done("La búsqueda tardó demasiado. Inténtalo de nuevo.");},15000);
    }
    private boolean playTrack(JSONObject song){
        finish();
        try{
            String id=song.getString("id");
            if(!Catalog.supported(id)&&!id.startsWith("content://"))throw new IllegalArgumentException();
            Deck d=host.deck;
            if(d.player.getMediaItemCount()==0)d.set(new JSONArray().put(song),0,0,true);
            else{
                int position=-1;
                for(int i=0;i<d.player.getMediaItemCount();i++){
                    if(d.player.getMediaItemAt(i).mediaId.equals(id)){position=i;break;}
                }
                if(position<0){
                    position=d.player.getCurrentMediaItemIndex()+1;
                    d.player.addMediaItem(position,d.item(song,false));
                }
                d.command("skip",new JSONObject().put("i",position));
            }
            status(song.optString("title")+" · "+song.optString("artist"));
            return true;
        }catch(Exception e){status("No pude abrir esa canción.");return false;}
    }
    private enum Cue { PICK, REQUEST, PREVIEW }
    private long lastWelcome;
    private void recommend(JSONObject args,int ticket){
        boolean preview=args.optBoolean("preview");
        JSONArray tracks=args.optJSONArray("songs");
        JSONObject song=tracks==null?null:tracks.optJSONObject(0);
        if(!preview&&song==null){done("Añade música a tu biblioteca para empezar.");return;}
        announce(args,song,ticket,preview?Cue.PREVIEW:Cue.PICK);
    }
    private void announce(JSONObject args,JSONObject song,int ticket,Cue cue){
        boolean preview=cue==Cue.PREVIEW,request=cue==Cue.REQUEST;
        String mode=args.optString("comment","ask"),speaker=args.optString("speaker","dora");
        if(!preview&&"radio".equals(mode)){
            finish();
            try{host.deck.radio.begin(args,song,request);status(song.optString("title")+" · "+song.optString("artist"));}
            catch(Exception e){stopRadio();status("No pude iniciar la radio.");}
            return;
        }
        if(!preview&&("off".equals(mode)||request)){
            stopRadio();playTrack(song);return;
        }
        if(preview){previewing=true;host.deck.radio.quiet(true);}
        var prefs=host.getSharedPreferences("hibi",0);
        String key=preview?"previewTurn":"turn";
        int turn=prefs.getInt(key,0);
        prefs.edit().putInt(key,(turn+1)%120).apply();
        long now=SystemClock.elapsedRealtime();
        boolean welcome=preview||cue==Cue.PICK&&(lastWelcome==0||now-lastWelcome>=30*60_000L);
        int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String mood=args.optString("mood","natural"),name=args.optString("name");
        String artist=song==null?"":song.optString("artist");
        String title=song==null?"":Titles.compact(song.optString("title"),artist);
        HibiVoice line=song==null?HibiVoice.line(name,mood,"",hour,turn):
            HibiVoice.introduce(name,mood,request?"request":args.optString("reason"),hour,turn,
                title,artist,args.optString("previous"),welcome);
        status(preview?"Preparando la muestra…":request?"Encontré "+title:"Preparando tu música…");
        Runnable play=()->{
            if(!valid(ticket))return;
            if(preview){done("Así suena este estilo.");return;}
            stopRadio();
            playTrack(song);
        };
        Runnable silent=()->{
            if(!valid(ticket))return;
            if(preview)done("Voz no disponible en este dispositivo.");
            else{host.event("toast","Voz no disponible en este dispositivo");play.run();}
        };
        // A slow preview or on-demand greeting must time out without blocking playback.
        host.main.postDelayed(()->{
            if(valid(ticket)&&!speaking){
                if(preview)done("La voz tardó demasiado. Vuelve a intentarlo.");else play.run();
            }
        },preview?20000:10000);
        engine.execute(()->{
            if(ticket!=generation)return;
            HibiClips generated=null;
            try{generated=HibiClips.take(host,args.optString("djLang","es"),preview?"next":"start");}
            catch(Exception missing){
                if(!"en".equals(args.optString("djLang")))try{generated=new HibiClips(Dora.synthesize(host,line,"pulso"),line.caption);}catch(Exception|LinkageError ignored){}
            }
            HibiClips file=generated;
            host.main.post(()->{
                if(!valid(ticket))return;
                if(file==null){silent.run();return;}
                try{
                    voice=new MediaPlayer();
                    voice.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
                    file.attach(host,voice);
                    voice.setOnCompletionListener(p->play.run());
                    voice.setOnErrorListener((p,a,b)->{silent.run();return true;});
                    voice.setOnPreparedListener(p->{
                        if(!valid(ticket))return;
                        try{
                            status(file.caption);
                            if(welcome&&!preview)lastWelcome=SystemClock.elapsedRealtime();
                            int duration=p.getDuration();
                            host.deck.mix.attach(p);
                            lowerVolume(.78f);
                            fade(ticket,.78f,.15f,0,180);
                            fade(ticket,.15f,1,Math.max(190,duration-340),340);
                            p.start();speaking=true;
                            host.main.postDelayed(play,Math.max(2000,duration+1500));
                        }catch(RuntimeException e){silent.run();}
                    });
                    voice.prepareAsync();
                }catch(Exception e){silent.run();}
            });
        });
    }
    private void fade(int ticket,float from,float to,int after,int duration){
        for(int i=1;i<=10;i++){
            float step=i/10f;
            host.main.postDelayed(()->{
                if(valid(ticket)&&lowered&&ducked!=null)
                    ducked.capture(from+(to-from)*step);
            },after+i*duration/10);
        }
    }
}
