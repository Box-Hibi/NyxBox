package io.github.boxhibi.nyxbox;

import android.content.res.AssetManager;
import android.media.MediaPlayer;
import android.media.AudioAttributes;
import android.os.*;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

final class Hibi {
    final MainActivity host;
    final ExecutorService engine=Executors.newSingleThreadExecutor();
    MediaPlayer voice;
    int generation;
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
    void finish(){
        ++generation;
        if(voice!=null){voice.release();voice=null;}
        if(lowered&&host.deck!=null)host.deck.player.setVolume(prior);
        lowered=false;
    }
    void stop(){finish();engine.shutdownNow();}
    void status(String value){host.event("hibiStatus",value);}
    void request(JSONObject args){
        finish();
        int ticket=generation;
        String query=args.optString("query").trim();
        boolean dj=query.isEmpty();
        if(query.length()>240)return;
        status(dj?"Revisando tus escuchas…":"Interpretando en el teléfono…");
        engine.execute(()->{
            JSONObject call=null;
            try{call=interpret(host.getAssets(),dj?"Recomienda una canción según mis gustos":query);}
            catch(Exception|LinkageError ignored){}
            JSONObject choice=call;
            host.main.post(()->{
                if(ticket!=generation||host.deck==null)return;
                try{
                    if(dj&&(choice==null||!"recommend_song".equals(choice.optString("name")))){recommend(args,ticket);return;}
                    if(choice==null){status("No pude interpretar la orden. Prueba «Siguiente canción».");return;}
                    Deck d=host.deck;
                    JSONObject input=choice.optJSONObject("arguments");
                    switch(choice.getString("name")){
                        case "recommend_song" -> {recommend(args,ticket);return;}
                        case "play_song" -> {
                            String match=input.getString("query").trim().toLowerCase(Locale.ROOT);
                            if(match.isEmpty())throw new JSONException("query");
                            JSONArray tracks=args.getJSONArray("songs");
                            for(int i=0;i<tracks.length();i++){
                                var track=tracks.getJSONObject(i);
                                if((track.optString("title")+" "+track.optString("artist")).toLowerCase(Locale.ROOT).contains(match)){
                                    start(track);return;
                                }
                            }
                            status("No encontré ese tema en tu selección.");return;
                        }
                        case "pause_music" -> d.player.pause();
                        case "resume_music" -> d.play();
                        case "next_song" -> d.command("next",new JSONObject());
                        case "previous_song" -> d.command("prev",new JSONObject());
                        case "seek_seconds" -> {
                            long ms=input.getLong("seconds");
                            if(ms<0||ms>86400||ms*1000>d.player.getDuration())throw new IllegalArgumentException();
                            d.command("seek",new JSONObject().put("ms",ms*1000));
                        }
                        default -> {status("Orden no disponible");return;}
                    }
                    status("Listo");
                }catch(Exception e){status("No pude aplicar esa orden.");}
            });
        });
    }
    void start(JSONObject song)throws Exception{
        String id=song.getString("id");
        if(!Catalog.supported(id)&&!id.startsWith("content://"))throw new IllegalArgumentException();
        host.deck.set(new JSONArray().put(song),0,0,true);
        status(song.optString("title")+" · "+song.optString("artist"));
    }
    void recommend(JSONObject args,int ticket)throws Exception{
        JSONArray tracks=args.getJSONArray("songs");
        if(tracks.length()==0){status("Añade música a tu biblioteca para empezar.");return;}
        JSONObject song=tracks.getJSONObject(0);
        String previous=host.deck.current();
        boolean personal=args.optBoolean("personal");
        String name=args.optString("name");
        status("Mi elección · "+song.optString("title"));
        engine.execute(()->{
            File generated=null;
            try{generated=Dora.greeting(host,name,personal);}catch(Exception|LinkageError e){android.util.Log.w("NyxBox","Voz no disponible",e);}
            File file=generated;
            host.main.post(()->{
                if(ticket!=generation||host.deck==null||!previous.equals(host.deck.current()))return;
                Runnable play=()->{
                    if(ticket!=generation||host.deck==null)return;
                    finish();
                    if(!previous.equals(host.deck.current()))return;
                    try{start(song);}catch(Exception ignored){status("No se pudo abrir esta canción.");}
                };
                if(file==null){host.event("toast","Voz no disponible en este dispositivo");play.run();return;}
                try{
                    voice=new MediaPlayer();
                    voice.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
                    voice.setDataSource(file.getAbsolutePath());
                    voice.setOnCompletionListener(p->play.run());
                    voice.setOnErrorListener((p,a,b)->{play.run();return true;});
                    voice.setOnPreparedListener(p->{
                        if(ticket!=generation||host.deck==null)return;
                        prior=host.deck.player.getVolume();lowered=true;
                        host.deck.player.setVolume(prior*.13f);p.start();
                    });
                    voice.prepareAsync();
                }catch(Exception e){play.run();}
            });
        });
    }
}
