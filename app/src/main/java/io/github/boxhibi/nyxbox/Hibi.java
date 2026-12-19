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
        ++generation;
        if(search!=null){search.cancel(true);search=null;}
        if(watched!=null){watched.removeListener(interrupt);watched=null;}
        if(voice!=null){voice.release();voice=null;}
        restoreVolume();
    }
    void stop(){finish();engine.shutdownNow();}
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
                    playTrack(track);
                });
            }catch(Exception|LinkageError e){
                host.main.post(()->{if(valid(ticket))done("No pude consultar el catálogo. Prueba de nuevo.");});
            }
        });
        host.main.postDelayed(()->{if(valid(ticket))done("La búsqueda tardó demasiado. Inténtalo de nuevo.");},15000);
    }
    private void playTrack(JSONObject song){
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
        }catch(Exception e){status("No pude abrir esa canción.");}
    }
    private void recommend(JSONObject args,int ticket){
        boolean preview=args.optBoolean("preview");
        JSONArray tracks=args.optJSONArray("songs");
        JSONObject song=tracks==null?null:tracks.optJSONObject(0);
        if(!preview&&song==null){done("Añade música a tu biblioteca para empezar.");return;}
        var prefs=host.getSharedPreferences("hibi",0);
        int turn=prefs.getInt("turn",0);
        prefs.edit().putInt("turn",(turn+1)%12).apply();
        HibiVoice line=HibiVoice.line(args.optString("name"),args.optString("mood"),preview?"":args.optString("reason"),
            Calendar.getInstance().get(Calendar.HOUR_OF_DAY),turn);
        status("Preparando la voz…");
        Runnable play=()->{
            if(!valid(ticket))return;
            if(preview)done("Así suena este estilo.");else playTrack(song);
        };
        Runnable silent=()->{
            if(!valid(ticket))return;
            if(preview)done("Voz no disponible en este dispositivo.");
            else{host.event("toast","Voz no disponible en este dispositivo");play.run();}
        };
        engine.execute(()->{
            if(ticket!=generation)return;
            File generated=null;
            try{generated=Dora.synthesize(host,line);}catch(Exception|LinkageError e){android.util.Log.w("NyxBox","Voz no disponible",e);}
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
                        try{
                            status(line.caption);lowerVolume(.14f);p.start();
                            host.main.postDelayed(play,Math.max(2000,p.getDuration()+1500));
                        }catch(RuntimeException e){silent.run();}
                    });
                    voice.prepareAsync();
                }catch(Exception e){silent.run();}
            });
        });
    }
}
