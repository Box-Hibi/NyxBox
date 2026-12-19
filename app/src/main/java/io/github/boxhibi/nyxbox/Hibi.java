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
    float prior=1;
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
    private Player watched,ducked;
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
        ducked=host.deck.player;
        prior=ducked.getVolume();lowered=true;
        ducked.setVolume(prior*level);
    }
    void restoreVolume(){
        if(lowered&&ducked!=null)ducked.setVolume(prior);
        lowered=false;ducked=null;
    }
    void finish(){
        ++generation;speaking=false;
        if(search!=null){search.cancel(true);search=null;}
        if(watched!=null){watched.removeListener(interrupt);watched=null;}
        if(voice!=null){voice.release();voice=null;}
        restoreVolume();
    }
    void stop(){stopRadio();finish();engine.shutdownNow();}
    void status(String value){host.event("hibiStatus",value);}
    private boolean valid(int ticket){return ticket==generation&&host.deck!=null&&!host.isDestroyed();}
    private void done(String message){finish();status(message);}
    void request(JSONObject args){
        finish();
        if(host.deck==null||!host.visible)return;
        int ticket=generation;
        String query=args.optString("query").trim();
        if(query.length()>240){status("Prueba una petición más corta.");return;}
        if(HibiWords.negative(query)){status("De acuerdo, dejo la música como está.");return;}
        watched=host.deck.player;watched.addListener(interrupt);
        if(query.isEmpty()){recommend(args,ticket);return;}
        String known=HibiWords.shortcut(query),title=HibiWords.track(query);
        if(!known.isEmpty()){command(known,null,args,ticket);return;}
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
                case "recommend_song" -> {recommend(args,ticket);return;}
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
    private void find(JSONObject args,String needle,int ticket){
        String query=HibiWords.clean(needle);
        if(query.isEmpty()||query.length()>160){done("Dime el nombre de la canción.");return;}
        Deck d=host.deck;
        String src=args.optString("provider","yt");
        boolean catalog=args.optBoolean("online",true)&&!"local".equals(src);
        status("Buscando «"+query+"»…");
        search=host.io.submit(()->{
            try{
                JSONObject found=match(d.vault.library(),query,false);
                if(found==null)found=match(args.optJSONArray("songs"),query,false);
                if(found==null&&catalog&&!Thread.currentThread().isInterrupted())
                    found=match(Catalog.search(query,src,"song"),query,true);
                JSONObject track=found;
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
    private enum Cue { PICK, REQUEST, PREVIEW, SEGUE }
    private Player radio;
    private int advances;
    private long lastWelcome;
    private final Player.Listener station=new Player.Listener(){
        @Override public void onMediaItemTransition(MediaItem item,int reason){
            if(item==null||reason==Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED){stopRadio();return;}
            if(reason!=Player.MEDIA_ITEM_TRANSITION_REASON_AUTO||!host.visible||radio==null||
               !radio.getPlayWhenReady()||++advances<3)return;
            advances=0;
            if(watched==null&&!lowered)host.event("hibiSegue",item.mediaId);
        }
    };
    void stopRadio(){
        if(radio!=null)radio.removeListener(station);
        radio=null;advances=0;
    }
    void segue(JSONObject args){
        if(radio==null||host.deck==null||radio!=host.deck.player||!host.visible||watched!=null||
            lowered||!radio.getPlayWhenReady()||radio.getCurrentPosition()>3000||
            !"radio".equals(args.optString("comment"))||!host.deck.current().equals(args.optString("id")))return;
        try{
            JSONObject song=host.deck.at(radio.getCurrentMediaItemIndex());
            watched=radio;watched.addListener(interrupt);
            announce(args,song,generation,Cue.SEGUE);
        }catch(Exception ignored){finish();}
    }
    private void recommend(JSONObject args,int ticket){
        boolean preview=args.optBoolean("preview");
        JSONArray tracks=args.optJSONArray("songs");
        JSONObject song=tracks==null?null:tracks.optJSONObject(0);
        if(!preview&&song==null){done("Añade música a tu biblioteca para empezar.");return;}
        announce(args,song,ticket,preview?Cue.PREVIEW:Cue.PICK);
    }
    private void announce(JSONObject args,JSONObject song,int ticket,Cue cue){
        boolean preview=cue==Cue.PREVIEW,segue=cue==Cue.SEGUE,request=cue==Cue.REQUEST;
        String mode=args.optString("comment","ask"),speaker=args.optString("speaker","dora");
        if(!preview&&!segue&&("off".equals(mode)||request&&!"radio".equals(mode))){
            stopRadio();playTrack(song);return;
        }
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
        if(!segue)status(preview?"Preparando la muestra…":request?"Encontré "+title:"Preparando tu música…");
        Runnable play=()->{
            if(!valid(ticket))return;
            if(segue){finish();return;}
            if(preview){done("Así suena este estilo.");return;}
            stopRadio();
            if(playTrack(song)&&"radio".equals(mode)){
                radio=host.deck.player;
                radio.addListener(station);
            }
        };
        Runnable silent=()->{
            if(!valid(ticket))return;
            if(preview)done("Voz no disponible en este dispositivo.");
            else{if(!segue)host.event("toast","Voz no disponible en este dispositivo");play.run();}
        };
        // Never hold a direct music request while a slow phone is rendering an introduction.
        host.main.postDelayed(()->{
            if(valid(ticket)&&!speaking){
                if(preview)done("La voz tardó demasiado. Vuelve a intentarlo.");else play.run();
            }
        },request?2700:segue?4000:preview?20000:10000);
        engine.execute(()->{
            if(ticket!=generation)return;
            File generated=null;
            try{generated=Dora.synthesize(host,line,speaker);}catch(Exception|LinkageError e){android.util.Log.w("NyxBox","Voz no disponible",e);}
            File file=generated;
            host.main.post(()->{
                if(!valid(ticket))return;
                if(file==null){silent.run();return;}
                try{
                    voice=new MediaPlayer();
                    voice.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
                    voice.setDataSource(file.getAbsolutePath());
                    voice.setOnCompletionListener(p->play.run());
                    voice.setOnErrorListener((p,a,b)->{silent.run();return true;});
                    voice.setOnPreparedListener(p->{
                        if(!valid(ticket))return;
                        if(segue&&(!host.visible||radio==null||!radio.isPlaying()||radio.getCurrentPosition()>5000)){
                            finish();return;
                        }
                        try{
                            if(!segue)status(line.caption);
                            if(welcome&&!preview)lastWelcome=SystemClock.elapsedRealtime();
                            int duration=p.getDuration();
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
                    ducked.setVolume(prior*(from+(to-from)*step));
            },after+i*duration/10);
        }
    }
}
