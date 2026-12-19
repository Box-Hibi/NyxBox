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
    private boolean live,dj;
    @Override public void onCreate(Bundle args){
        super.onCreate(args);
        dj=args!=null&&"true".equals(args.getString("dj"));
        live=args!=null && "true".equals(args.getString("live"));
        start();
    }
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
            if(SystemClock.elapsedRealtime()>deadline)throw new AssertionError(reason+ui(()->deck==null?"":" · "+deck.state(deck.rev)+" · "+deck.player.getPlayerError()));
            Thread.sleep(35);
        }
    }
    private static final String SECOND="https://www.youtube.com/watch?v=NyxTestFil2";
    // Silence is test data only. There is no sample audio in the application.
    private static File silence(Context app)throws Exception{
        File result=new File(app.getCacheDir(),"fixture.wav");
        int bytes=12*32000;
        var wav=java.nio.ByteBuffer.allocate(bytes+44).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes()).putInt(bytes+36).put("WAVEfmt ".getBytes()).putInt(16)
            .putShort((short)1).putShort((short)1).putInt(16000).putInt(32000).putShort((short)2)
            .putShort((short)16).put("data".getBytes()).putInt(bytes);
        java.nio.file.Files.write(result.toPath(),wav.array());return result;
    }
    static final class Segment extends java.net.HttpURLConnection {
        final int start,end;final byte[] all;final boolean truncated;
        Segment(int start,byte[] all,boolean truncated)throws java.io.IOException{
            super(new java.net.URL("https://test.invalid/audio"));
            this.start=start;this.all=all;this.end=Math.min(start+200000,all.length);this.truncated=truncated;
        }
        public void connect(){} public boolean usingProxy(){return false;} public void disconnect(){}
        @Override public int getResponseCode(){return 206;}
        @Override public String getContentType(){return "audio/wav";}
        @Override public String getHeaderField(String name){
            return name.equals("Content-Range")?"bytes "+start+"-"+(end-1)+"/"+all.length:null;
        }
        @Override public java.io.InputStream getInputStream(){
            if(start!=0 && !("bytes="+start+"-").equals(getRequestProperty("Range")))
                throw new AssertionError("Falta intervalo");
            return new java.io.ByteArrayInputStream(all,start,end-start-(truncated?1:0));
        }
    }
    void checkDownloads(File audio)throws Exception{
        final byte[] all=java.nio.file.Files.readAllBytes(audio.toPath());
        File tmp=new File(audio.getParentFile(),"test-download.part");
        String id="https://www.youtube.com/watch?v=TestOffline";
        AtomicInteger part=new AtomicInteger();
        try{
            try{
                Vault.transfer(id,tmp,url->new Segment(0,all,true),(n,total)->{});
                throw new AssertionError("Se aceptó una descarga incompleta");
            }catch(java.io.IOException expected){}
            long n=Vault.transfer(id,tmp,url->new Segment(part.getAndIncrement()*200000,all,false),(written,total)->{
                if(written>total)throw new AssertionError("Progreso inválido");
            });
            if(n!=all.length||part.get()!=2||!Arrays.equals(java.nio.file.Files.readAllBytes(tmp.toPath()),all))
                throw new AssertionError("Descarga corrupta");
            JSONObject song=new JSONObject().put("id",id).put("title","Prueba").put("kind","song");
            deck.vault.saveDownload(song,tmp);
            var cover=android.graphics.Bitmap.createBitmap(1200,1200,android.graphics.Bitmap.Config.ARGB_8888);
            cover.eraseColor(0xff8f2c77);
            try(var out=new java.io.FileOutputStream(tmp)){cover.compress(android.graphics.Bitmap.CompressFormat.JPEG,95,out);}
            cover.recycle();
            if(!deck.vault.storeCover(id,tmp)||!deck.vault.library().toString().contains("localCover"))
                throw new AssertionError("No se guardó la portada");
            var bounds=new android.graphics.BitmapFactory.Options();bounds.inJustDecodeBounds=true;
            android.graphics.BitmapFactory.decodeFile(deck.vault.art(id).getAbsolutePath(),bounds);
            if(bounds.outWidth!=1200)throw new AssertionError("Resolución de la portada");
            if(deck.vault.local(id)==null||!song.getBoolean("downloaded")||!deck.vault.prefs.contains(id))
                throw new AssertionError("Falta en Descargas");
            ui(()->{deck.set(new JSONArray().put(song),0,0,true);return null;});
            until(()->deck.player.isPlaying()&&deck.current().equals(id),"No se pudo abrir la descarga");
            ui(()->{deck.player.pause();deck.player.clearMediaItems();return null;});
        }finally{tmp.delete();deck.vault.forget(id);}
    }
    private static void checkFeed()throws Exception{
        JSONObject p=new JSONObject("{\"playlistItemData\":{\"videoId\":\"NyxTestFile\"},\"flexColumns\":[{\"musicResponsiveListItemFlexColumnRenderer\":{\"text\":{\"runs\":[{\"text\":\"Song\"}]}}},{\"musicResponsiveListItemFlexColumnRenderer\":{\"text\":{\"runs\":[{\"text\":\"Name\"}]}}}]}");
        JSONObject clip=new JSONObject("{\"title\":{\"runs\":[{\"text\":\"Clip\"}]},\"navigationEndpoint\":{\"watchEndpoint\":{\"videoId\":\"NyxTestFil2\",\"watchEndpointMusicSupportedConfigs\":{\"watchEndpointMusicConfig\":{\"musicVideoType\":\"MUSIC_VIDEO_TYPE_OMV\"}}}}}");
        JSONArray cards=new JSONArray().put(new JSONObject().put("musicResponsiveListItemRenderer",p))
            .put(new JSONObject().put("musicTwoRowItemRenderer",clip)).put(new JSONObject().put("musicTwoRowItemRenderer",clip));
        JSONArray groups=MusicFeed.shelves(new JSONObject().put("contents",new JSONObject().put("musicCarouselShelfRenderer",new JSONObject().put("contents",cards))));
        JSONArray result=groups.getJSONObject(0).getJSONArray("items");
        if(result.length()!=2||!result.getJSONObject(1).getBoolean("clip")||
            !result.getJSONObject(0).getString("artist").equals("Name"))throw new AssertionError("Error en las secciones");
    }
    @Override public void onStart(){
        Context app=getTargetContext();
        Bundle report=new Bundle();
        int result=Activity.RESULT_CANCELED;
        boolean attached=false;
        try{
            if(dj){
                StringBuilder info=new StringBuilder();
                try{
                    var tool=Hibi.interpret(app.getAssets(),"pasa a la siguiente canción");
                    info.append("Cactus ").append(tool).append("\n");
                }catch(Throwable e){info.append(e.toString()).append("\n");}
                try{
                    var wav=Dora.greeting(app,"Joshua",true);
                    info.append("Kokoro WAV bytes ").append(wav.length());
                }catch(Throwable e){info.append(android.util.Log.getStackTraceString(e));}
                report.putString("stream",info.toString());result=Activity.RESULT_OK;return;
            }
            if(live){
                StringBuilder findings=new StringBuilder();
                for(String area:new String[]{"home","charts"}){
                    long start=SystemClock.elapsedRealtime();
                    try{
                        JSONArray groups=MusicFeed.load(area);
                        findings.append(area).append(" shelves=").append(groups.length());
                    }catch(Exception|LinkageError e){
                        findings.append(area).append(" ").append(e.getClass().getSimpleName());
                        if(e.getCause()!=null)findings.append(" / ").append(e.getCause().getClass().getSimpleName());
                    }
                    findings.append(" ").append(SystemClock.elapsedRealtime()-start).append(" ms\n");
                }
                report.putString("stream",findings.toString());
                result=Activity.RESULT_OK;
                return;
            }
            if(!"[]".equals(app.getSharedPreferences("session",0).getString("queue","[]")))
                throw new AssertionError("Usa un emulador de prueba sin cola guardada.");
            // Exercise the same foreground audio focus path as a play tap on Android 15+.
            var screen=(MainActivity)startActivitySync(new Intent(app,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            try{until(()->screen.visible&&screen.ready&&screen.hasWindowFocus(),"La app no pasó al primer plano");}
            catch(AssertionError failure){
                var info=new java.util.concurrent.CompletableFuture<String>();
                ui(()->{screen.web.evaluateJavascript("[document.readyState,typeof receive,typeof Nyx,document.body.childElementCount,document.body.innerText.slice(0,60)]",info::complete);return null;});
                throw new AssertionError("visible="+screen.visible+" ready="+screen.ready+" focus="+ui(screen::hasWindowFocus)+" dom="+info.get(3,TimeUnit.SECONDS),failure);
            }
            attached=app.bindService(new Intent(app,Deck.class).setAction("nyx.local"),this,Context.BIND_AUTO_CREATE);
            if(!attached||!bound.await(12,TimeUnit.SECONDS))throw new AssertionError("Falta servicio");
            ui(()->{
                deck.mix.update(new JSONObject().put("level",83));
                deck.mix.update(new JSONObject().put("game",true));
                if(Math.abs(deck.player.getVolume()-.25f)>.01f)throw new AssertionError("Game volume");
                deck.mix.speech(0);deck.mix.update(new JSONObject().put("level",32));
                if(deck.player.getVolume()>.05f)throw new AssertionError("Voice level");
                deck.mix.speech(1);
                if(Math.abs(deck.player.getVolume()-.32f)>.01f)throw new AssertionError("Game volume changed");
                deck.mix.update(new JSONObject().put("game",false));
                if(Math.abs(deck.player.getVolume()-.83f)>.01f)throw new AssertionError("Music volume lost");
                deck.mix.update(new JSONObject().put("level",100));
                return null;
            });
            var token=new androidx.media3.session.SessionToken(app,new ComponentName(app,Deck.class));
            var connection=ui(()->new androidx.media3.session.MediaController.Builder(app,token).buildAsync());
            var external=connection.get(12,TimeUnit.SECONDS);
            var browse=ui(()->new androidx.media3.session.MediaBrowser.Builder(app,token).buildAsync()).get(12,TimeUnit.SECONDS);
            var root=ui(()->browse.getLibraryRoot(null)).get(10,TimeUnit.SECONDS);
            if(root.value==null||!LibraryBridge.ROOT.equals(root.value.mediaId))throw new AssertionError("Raíz del catálogo");
            if(ui(()->browse.getChildren(LibraryBridge.ROOT,0,8,null)).get(10,TimeUnit.SECONDS).value.size()!=3)throw new AssertionError("Carpetas");
            ui(()->{browse.release();return null;});
            checkFeed();
            if(!PublicPlaylist.page("https://open.spotify.com/intl-es/playlist/37i9dQZEVXbJlM6nvL1nD1?si=example").equals("https://open.spotify.com/embed/playlist/37i9dQZEVXbJlM6nvL1nD1")
                ||PublicPlaylist.page("https://music.apple.com/ec/playlist/abc/pl.41b0d399afea495699dbc7660994a96c").isEmpty()
                ||!PublicPlaylist.page("https://open.spotify.com@invalid.test/playlist/37i9dQZEVXbJlM6nvL1nD1").isEmpty())throw new AssertionError("Enlace de playlist");
            var sp=PublicPlaylist.parse("<script type='application/json' id='__NEXT_DATA__'>{props:{pageProps:{state:{data:{entity:{title:'Viaje',trackList:[{uri:'spotify:track:x',title:'Sol',subtitle:'Danny Ocean'}]}}}}}}</script>",true);
            var am=PublicPlaylist.parse("<script type='application/ld+json' id='schema:music-playlist'>{name:'Viaje'}</script><script type='application/json' id='serialized-server-data'>{data:[{data:{sections:[{items:[{duration:123,artistName:'Danny Ocean',title:'Sol'}]}]}}]}</script>",false);
            if(!sp.name.equals(am.name)||!Arrays.equals(sp.entries.get(0),am.entries.get(0)))throw new AssertionError("Playlist pública");
            var matches=new JSONArray().put(new JSONObject().put("id",ID).put("kind","song").put("artist","Danny Ocean").put("title","Sol"));
            if(PublicPlaylist.choose("Sol","Danny Ocean",matches)==null||PublicPlaylist.choose("Sol","Anuel AA",matches)!=null)throw new AssertionError("Cruce por artista");
            String lists="";
            String[] example=null;
            for(String site:new String[]{"spotify","apple"}){
                File html=new File(app.getCacheDir(),site+".html");
                if(!html.isFile()||html.length()<100)continue;
                try{
                    PublicPlaylist pl=PublicPlaylist.parse(new String(java.nio.file.Files.readAllBytes(html.toPath()),"UTF-8"),site.equals("spotify"));
                    lists+=" "+site+"="+pl.entries.size();
                    if(example==null)example=pl.entries.get(0);
                }catch(Exception unavailable){lists+=" "+site+"=unavailable";}
            }
            if(example!=null){
                try{
                    var resolved=PublicPlaylist.resolve(example[0],example[1]);
                    lists+=resolved==null?" liveMatch=none":" liveMatch=ok";
                }catch(Exception ignored){lists+=" liveMatch=unavailable";}
            }
            var intro=HibiVoice.introduce("Joshua","natural","like",14,0,"Me Rehúso","Danny Ocean","",true);
            var firstVoice=Dora.synthesize(app,intro,"dora");
            var secondVoice=Dora.synthesize(app,intro,"alex");
            var pulso=Dora.synthesize(app,intro,"pulso");
            if(pulso.length()<24044||Arrays.equals(java.nio.file.Files.readAllBytes(pulso.toPath()),java.nio.file.Files.readAllBytes(firstVoice.toPath())))throw new AssertionError("Pulso sin audio");
            if(firstVoice.equals(secondVoice)||firstVoice.length()<24044||secondVoice.length()<24044||
                Arrays.equals(java.nio.file.Files.readAllBytes(firstVoice.toPath()),java.nio.file.Files.readAllBytes(secondVoice.toPath())))
                throw new AssertionError("Las dos voces deben producir audio diferente");
            try(var spot=app.getAssets().open("air/es-start-0.wav")){
                java.nio.file.Files.copy(spot,new File(app.getCacheDir(),"test-pulso.wav").toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            android.util.Log.i("HibiTest","Dora "+firstVoice.length()+" bytes, Alex "+secondVoice.length()+" bytes");

            ui(()->{deck.automatic=false;return null;});
            File chart=new File(app.getCacheDir(),"test-chart.json");
            if(chart.exists()){
                String json=new String(java.nio.file.Files.readAllBytes(chart.toPath()),java.nio.charset.StandardCharsets.UTF_8);
                JSONArray parsed=MusicFeed.shelves(new JSONObject(json));
                java.util.Set<String> kinds=new java.util.HashSet<>();
                for(int i=0;i<parsed.length();i++){
                    JSONArray values=parsed.getJSONObject(i).getJSONArray("items");
                    for(int j=0;j<values.length();j++)kinds.add(values.getJSONObject(j).getString("kind"));
                }
                if(!kinds.containsAll(Arrays.asList("album","list","artist")))throw new AssertionError("Secciones obtenidas "+kinds);
                report.putString("chart",kinds.toString());
            }
            ui(()->{
                var layout=VerseWidget.base(app).apply(app,new android.widget.FrameLayout(app));
                if(layout.findViewById(R.id.verse)==null||layout.findViewById(R.id.wordMode)==null)
                    throw new AssertionError("Widget de letras");
                var lyrics=new VerseWidget.Sync(deck);
                lyrics.parse("[00:01.00]<00:01.00>Hola <00:02.50>mundo\\n[00:04.00]Fin".replace("\\n","\n"));
                if(!"Hola mundo".equals(lyrics.lines.get(1000L)))throw new AssertionError("LRC avanzado");
                return null;
            });
            File valid=silence(app);
            checkDownloads(valid);
            var miss=new Catalog.Source(Uri.fromFile(new File(app.getCacheDir(),"missing.wav")).toString(),"WAV",128,"missing");
            var wav=new Catalog.Source(Uri.fromFile(valid).toString(),"WAV",96,"valid");
            String key=Catalog.key(ID,false,false);
            Catalog.streams.put(Catalog.key(SECOND,false,false),new Catalog.Options(Arrays.asList(wav)));
            JSONObject bad=new JSONObject().put("kind","song").put("id",ID).put("title","Prueba");
            JSONObject local=new JSONObject().put("kind","song").put("id",SECOND).put("title","Segunda");
            JSONArray tracks=new JSONArray().put(bad).put(local);
            if(Hibi.match(tracks,"segunda",true)!=local||Hibi.match(tracks,"no existe",true)!=null)
                throw new AssertionError("Selección de Hibi");
            ui(()->{
                boolean auto=deck.automatic,low=deck.low;
                try{
                    deck.automatic=false;deck.low=false;
                    Catalog.streams.put(key,new Catalog.Options(Arrays.asList(wav)));
                    Catalog.streams.put(Catalog.key(ID,true,false),new Catalog.Options(Arrays.asList(miss)));
                    Deck.AudioReader first=deck.new AudioReader();
                    if(first.resolve(ID)!=wav)throw new AssertionError("Fuente inicial");
                    deck.low=true;
                    if(first.resolve(ID)!=wav||deck.new AudioReader().resolve(ID)!=miss)
                        throw new AssertionError("Calidad compartida entre reproducciones");
                }finally{deck.low=low;deck.automatic=auto;Catalog.invalidate(ID);}
                return null;
            });
            File clip=new File(app.getCacheDir(),"test-video.mp4");
            if(clip.length()>0){
                var mp4=new Catalog.Source(Uri.fromFile(clip).toString(),"AVC",0,"clip");
                var surfaceTexture=new android.graphics.SurfaceTexture(false);
                var surface=new android.view.Surface(surfaceTexture);
                AtomicBoolean frame=new AtomicBoolean();
                var listener=new androidx.media3.common.Player.Listener(){
                    @Override public void onRenderedFirstFrame(){frame.set(true);}
                };
                try{
                    ui(()->{
                        deck.low=false;deck.videoHeight=720;deck.meter.listening=true;
                        if(!"Todo fue".equals(Titles.compact("Lenín Ramírez - Todo fue (Letra Oficial) 🔥 #Lenin","Lenín Ramírez")))
                            throw new AssertionError("Título");
                        var picture=android.graphics.Bitmap.createBitmap(32,32,android.graphics.Bitmap.Config.ARGB_8888);
                        picture.eraseColor(0xff22aacc);
                        var file=deck.vault.art(ID);file.getParentFile().mkdirs();
                        try(var output=new java.io.FileOutputStream(file)){picture.compress(android.graphics.Bitmap.CompressFormat.JPEG,90,output);}
                        Catalog.streams.put(key,new Catalog.Options(Arrays.asList(wav)));
                        Catalog.streams.put(Catalog.key(ID,false,true)+"|split720",new Catalog.Options(Arrays.asList(mp4)));
                        deck.screen.setVideoSurface(surface);
                        deck.screen.addListener(listener);
                        deck.set(tracks,0,0,true,true);return null;
                    });
                    until(()->frame.get() && deck.meter.captured>0 && NowWidget.art!=null && deck.player.getAudioFormat()!=null && deck.screen.getVideoFormat()!=null &&
                        deck.player.isPlaying(),"Sin fotograma de vídeo y sonido simultáneos");
                    ui(()->{
                        if(deck.meter.captured==0)throw new AssertionError("Faltan muestras PCM");
                        if(NowWidget.art==null||deck.art.tint.isEmpty())throw new AssertionError("Falta portada local");
                        var before=deck.player.getCurrentMediaItem();long pos=deck.player.getCurrentPosition();
                        deck.toggleVideo(false);
                        if(deck.player.getCurrentMediaItem()!=before||deck.player.getCurrentPosition()<pos||!deck.player.isPlaying())
                            throw new AssertionError("El vídeo interrumpió el audio");
                        return null;
                    });
                    until(()->deck.player.isPlaying() && deck.screen.getVideoFormat()==null && deck.current().equals(ID),
                        "No volvió a la pista de audio");
                    report.putString("video","OK");deck.vault.art(ID).delete();
                }finally{
                    ui(()->{deck.player.pause();deck.screen.removeListener(listener);deck.screen.clearVideoSurface(surface);return null;});
                    surface.release();surfaceTexture.release();
                }
            }
            AtomicInteger errors=new AtomicInteger();
            ui(()->{
                deck.low=false;deck.player.setSkipSilenceEnabled(false);
                deck.set(new JSONArray().put(new JSONObject().put("id","demo:0")).put(local).put(bad),1,0,false);
                if(!deck.current().equals(SECOND)||deck.player.getMediaItemCount()!=2)throw new AssertionError("Migración de cola");
                deck.command("move",new JSONObject().put("i",0).put("to",1));
                if(!deck.current().equals(SECOND)||deck.player.getCurrentMediaItemIndex()!=1)throw new AssertionError("Cambio de orden");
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
            until(()->deck.player.isPlaying()&&deck.current().equals(SECOND)&&deck.player.getCurrentPosition()>1200,"Salto interrumpido");
            ui(()->{external.pause();return null;});
            until(()->!deck.player.getPlayWhenReady(),"MediaSession no recibió pausa");
            ui(()->{external.seekTo(700);external.play();return null;});
            until(()->deck.player.isPlaying(),"MediaSession no reanudó");
            var artistPool=new JSONArray().put(new JSONObject(bad.toString()).put("artist","Anuel AA"))
                .put(new JSONObject(local.toString()).put("artist","Bad Bunny - Topic"));
            if(!Hibi.choices("bad bunny",true,"",artistPool).getJSONObject(0).getString("id").equals(SECOND)
                    ||Hibi.choices("bad bunny",true,"",new JSONArray().put(artistPool.get(0))).length()!=0)
                throw new AssertionError("Se sustituyó al artista solicitado");
            // The prerecorded clips must work without warming any speech cache.
            File archive=new File(app.getCacheDir(),"dictation-es.zip");
            if(archive.isFile()){
                try(var src=new java.io.FileInputStream(archive)){LocalDictation.installFrom(app,"es",src);}
                try(var mdl=new org.vosk.Model(LocalDictation.path(app,"es").getAbsolutePath());
                    var rec=new org.vosk.Recognizer(mdl,16000f)){
                    rec.acceptWaveForm(new short[1600],1600);
                    if(!new JSONObject(rec.getFinalResult()).has("text"))throw new AssertionError("Reconocimiento local");
                    lists+=" Vosk=ok";
                }
            }
            String lrc=LyricSearch.ttml("<tt><body><p begin='00:01.50'><span begin='1.5s' end='2s'>Hola</span> <span begin='2.1s'>mundo</span></p></body></tt>",5);
            if(!lrc.contains("[00:01.500]")||!lrc.contains("<00:02.100>mundo"))throw new AssertionError("TTML "+lrc);
            for(String lang:new String[]{"es","en"})for(String group:new String[]{"start","request","next","mid"}){
                var spot=HibiClips.take(app,lang,group);
                var sample=new android.media.MediaPlayer();
                try{spot.attach(app,sample);sample.prepare();if(sample.getDuration()<400||spot.caption.isEmpty())throw new AssertionError("Audio");}
                finally{sample.release();}
            }
            ui(()->{
                app.getSharedPreferences("hibi",0).edit().putInt("radioTurn",0).apply();
                deck.player.pause();deck.player.clearMediaItems();
                deck.mix.update(new JSONObject().put("level",71));
                Catalog.streams.put(key,new Catalog.Options(Arrays.asList(wav)));
                deck.radio.begin(new JSONObject().put("speaker","pulso").put("songs",tracks).put("online",false),bad,true);
                return null;
            });
            until(()->deck.radio.active&&deck.player.isPlaying()&&!deck.radio.caption.isEmpty()&&deck.player.getVolume()<.45f,"Sin mezcla de voz");
            ui(()->{external.pause();return null;});
            until(()->deck.radio.caption.isEmpty()&&Math.abs(deck.player.getVolume()-.71f)<.01,"No recuperó el volumen");
            ui(()->{deck.player.seekTo(11000);deck.player.play();return null;});
            until(()->deck.radio.active&&deck.current().equals(SECOND)&&deck.player.isPlaying()&&!deck.radio.caption.isEmpty(),"Sin presentación al avanzar");
            ui(()->{
                deck.radio.stop();
                if(Math.abs(deck.player.getVolume()-.71f)>.01f||!deck.player.isPlaying())throw new AssertionError("Final de radio");
                external.release();deck.player.pause();deck.player.clearMediaItems();deck.save(true);return null;
            });
            if(!app.getSharedPreferences("session",0).edit().putString("queue","[]").commit())
                throw new AssertionError("Fallo al limpiar la cola de prueba");
            report.putString("stream","OK: MediaSession, radio mix + advance, Kokoro Pulso + Dora + Alex,"+lists+" feed, offline download, truncation, migration, reorder, recovery, position, pause and skip"+
                (report.containsKey("chart")?", chart":"")+(report.containsKey("video")?", video + audio, PCM, cover + tint, title, lyrics widget":""));result=Activity.RESULT_OK;
        }catch(Throwable failure){report.putString("stream",android.util.Log.getStackTraceString(failure));}
        finally{if(attached)app.unbindService(this);finish(result,report);}
    }
}
