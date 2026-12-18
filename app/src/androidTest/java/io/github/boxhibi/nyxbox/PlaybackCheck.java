package io.github.boxhibi.nyxbox;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.*;
import android.net.Uri;
import android.os.*;
import java.io.File;
import java.util.Arrays;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.json.*;

/** Device-only recovery check. Run on a disposable emulator with an empty queue. */
public final class PlaybackCheck extends Instrumentation implements ServiceConnection {
    private final CountDownLatch bound=new CountDownLatch(1);
    private Deck deck;
    private static final String ID="https://www.youtube.com/watch?v=NyxTestFile";
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onServiceConnected(ComponentName name,IBinder binder){
        deck=((Deck.Link)binder).get();bound.countDown();
    }
    @Override public void onServiceDisconnected(ComponentName name){}
    private <T> T ui(Callable<T> task) throws Exception {
        FutureTask<T> future=new FutureTask<>(task);
        runOnMainSync(future);return future.get();
    }
    private void until(Callable<Boolean> check,String reason) throws Exception {
        long deadline=SystemClock.elapsedRealtime()+12000;
        while(!ui(check)){
            if(SystemClock.elapsedRealtime()>deadline)throw new AssertionError(reason);
            Thread.sleep(35);
        }
    }
    @Override public void onStart(){
        Context app=getTargetContext();
        Bundle report=new Bundle();
        int result=Activity.RESULT_CANCELED;
        boolean attached=false;
        try{
            if(!"[]".equals(app.getSharedPreferences("session",0).getString("queue","[]")))
                throw new AssertionError("Usa un emulador de prueba sin cola guardada.");
            attached=app.bindService(new Intent(app,Deck.class).setAction("nyx.local"),this,Context.BIND_AUTO_CREATE);
            if(!attached||!bound.await(12,TimeUnit.SECONDS))throw new AssertionError("Falta servicio");
            File valid=deck.vault.render("demo:0");
            var miss=new Catalog.Source(Uri.fromFile(new File(app.getCacheDir(),"missing.wav")).toString(),"WAV",128,"missing");
            var wav=new Catalog.Source(Uri.fromFile(valid).toString(),"WAV",96,"valid");
            String key=Catalog.key(ID,false,false);
            JSONObject bad=new JSONObject().put("kind","song").put("id",ID).put("title","Prueba");
            JSONObject local=new JSONObject().put("kind","song").put("id","demo:1").put("title","Segunda");
            JSONArray tracks=new JSONArray().put(bad).put(local);
            AtomicInteger errors=new AtomicInteger();
            ui(()->{
                deck.low=false;
                deck.player.addListener(new androidx.media3.common.Player.Listener(){
                    @Override public void onPlayerError(androidx.media3.common.PlaybackException e){errors.incrementAndGet();}
                });
                Catalog.streams.put(key,new Catalog.Options(Arrays.asList(miss,wav)));
                deck.set(tracks,0,2400,true);return null;
            });
            until(()->deck.player.isPlaying() && deck.player.getCurrentPosition()>=2400,"No recuperó la posición");
            if(errors.get()!=1)throw new AssertionError("Fallos esperados 1, observados "+errors.get());
            ui(()->{
                deck.player.pause();Catalog.streams.put(key,new Catalog.Options(Arrays.asList(miss,wav)));
                deck.set(tracks,0,0,true);return null;
            });
            until(()->deck.recovering,"Falta reintento al pausar");
            ui(()->{deck.command("toggle",new JSONObject());return null;});
            Thread.sleep(1200);
            if(ui(()->deck.player.getPlayWhenReady()||deck.recovering))throw new AssertionError("Reanudación después de pausa");
            ui(()->{
                Catalog.streams.put(key,new Catalog.Options(Arrays.asList(miss,wav)));
                deck.set(tracks,0,0,true);return null;
            });
            until(()->deck.recovering,"Falta reintento al saltar");
            ui(()->{deck.command("next",new JSONObject());return null;});
            until(()->deck.player.isPlaying()&&deck.current().equals("demo:1")&&deck.player.getCurrentPosition()>1200,"Salto interrumpido");
            ui(()->{deck.player.pause();deck.player.clearMediaItems();deck.save(true);return null;});
            if(!app.getSharedPreferences("session",0).edit().putString("queue","[]").commit())
                throw new AssertionError("Fallo al limpiar la cola de prueba");
            report.putString("stream","OK: recovery, position, pause and skip");result=Activity.RESULT_OK;
        }catch(Throwable failure){report.putString("stream",android.util.Log.getStackTraceString(failure));}
        finally{if(attached)app.unbindService(this);finish(result,report);}
    }
}
