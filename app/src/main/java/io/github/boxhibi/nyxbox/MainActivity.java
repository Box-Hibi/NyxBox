package io.github.boxhibi.nyxbox;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.FrameLayout;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import org.json.*;

public final class MainActivity extends Activity implements ServiceConnection, Deck.Listener {
    static final String ORIGIN="https://nyxbox.invalid/";
    final ExecutorService io=Executors.newFixedThreadPool(4);
    final Handler main=new Handler(Looper.getMainLooper());
    WebView web;
    FrameLayout frame;
    TextureView texture;
    CatIntro intro;
    Deck deck;
    final PlaylistImport importing=new PlaylistImport(this);
    final Hibi hibi=new Hibi(this);
    final HibiMic mic=new HibiMic(this);
    private boolean showInbox;
    private void acceptIntent(Intent i){
        if(i!=null&&"io.github.boxhibi.OPEN_INBOX".equals(i.getAction())){
            showInbox=true;
            if(ready){showInbox=false;event("openInbox",true);}
        }
    }
    @Override public boolean onKeyDown(int key,android.view.KeyEvent e){
        if(visible&&deck!=null&&deck.mix.localKeys()&&(key==android.view.KeyEvent.KEYCODE_VOLUME_UP||key==android.view.KeyEvent.KEYCODE_VOLUME_DOWN)){
            deck.mix.adjust(key==android.view.KeyEvent.KEYCODE_VOLUME_UP?5:-5);return true;
        }
        return super.onKeyDown(key,e);
    }
    @Override protected void onNewIntent(Intent i){
        super.onNewIntent(i);setIntent(i);acceptIntent(i);
    }
    boolean ready,visible,bound;
    int topInset;
    void applyTopInset(){
        if(ready)event("inset",Math.round(topInset/getResources().getDisplayMetrics().density));
    }
    String export="",lyricId="";
    int seen=-1;
    boolean watching,launchBubble,halo;
    long lastHalo;
    void sampleBackdrop(){
        if(!halo||!texture.isAvailable()||texture.getVisibility()!=View.VISIBLE||!deck.player.isPlaying()||SystemClock.elapsedRealtime()-lastHalo<1100)return;
        lastHalo=SystemClock.elapsedRealtime();
        try{
            var image=texture.getBitmap(24,14);
            if(image==null)return;
            var bytes=new ByteArrayOutputStream();image.compress(android.graphics.Bitmap.CompressFormat.JPEG,72,bytes);image.recycle();
            event("halo",android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP));
        }catch(Exception ignored){}
    }
    final Runnable sample=new Runnable(){
        public void run(){
            if(!visible||!watching)return;
            if(deck!=null&&deck.player.isPlaying()&&SystemClock.elapsedRealtime()-deck.meter.captured<350)
                event("spectrum",JSONObject.wrap(deck.meter.levels));
            main.postDelayed(this,56);
        }
    };
    void monitor(boolean enabled){
        watching=enabled;main.removeCallbacks(sample);
        if(deck!=null)deck.meter.listening=enabled&&visible;
        if(visible&&enabled)sample.run();
    }
    final Runnable tick=new Runnable(){
        public void run(){
            if(!visible)return;
            if(deck!=null && ready){
                try{sampleBackdrop();event("state",deck.state(seen));seen=deck.rev;}catch(Exception ignored){}
            }
            main.postDelayed(this,450);
        }
    };
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);acceptIntent(getIntent());
        frame=new FrameLayout(this);
        frame.setBackgroundColor(baseColor);
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(baseColor));
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            getWindow().setStatusBarColor(Color.TRANSPARENT);
        }
        intro=new CatIntro(this);
        frame.addView(intro);
        setContentView(frame);
        frame.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){
                var b=insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                topInset=b.top;
                v.setPadding(b.left,0,b.right,b.bottom);
                applyTopInset();
                return WindowInsets.CONSUMED;
            }
            return insets;
        });
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
            android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::goBack);
        frame.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
            @Override public boolean onPreDraw(){
                frame.getViewTreeObserver().removeOnPreDrawListener(this);
                frame.post(MainActivity.this::openLibrary);
                return true;
            }
        });
    }
    private void openLibrary(){
        if(isFinishing()||isDestroyed())return;
        web=new WebView(this);
        web.setBackgroundColor(0xff100f19);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        frame.addView(web,0);
        texture=new TextureView(this);
        texture.setVisibility(View.GONE);
        texture.setOpaque(false);
        frame.addView(texture,1,new FrameLayout.LayoutParams(1,1));
        WebSettings s=web.getSettings();
        s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.addJavascriptInterface(new Bridge(),"Nyx");
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
                String url=r.getUrl().toString();
                if(!url.startsWith(ORIGIN))return null;
                String path=url.substring(ORIGIN.length());
                try{
                    if(path.matches("pic/[0-9a-f-]{36}\\.jpg"))return new WebResourceResponse("image/jpeg",null,new FileInputStream(new File(getFilesDir(),"pictures/"+path.substring(4))));
                    if(path.matches("art/[0-9a-f-]{36}\\.jpg")) return new WebResourceResponse("image/jpeg",null,
                        new FileInputStream(new File(getFilesDir(),"tracks/"+path.substring(4))));
                    if(path.equals("hibi-covers.png"))return new WebResourceResponse("image/png",null,getAssets().open(path));
                    if(!path.matches("[a-z0-9.-]+\\.(js|html|css|svg|webp)")) throw new IOException();
                    String mime=path.endsWith(".html")?"text/html":path.endsWith(".js")?"application/javascript":
                        path.endsWith(".webp")?"image/webp":path.endsWith(".svg")?"image/svg+xml":"text/css";
                    return new WebResourceResponse(mime,path.endsWith(".webp")?null:"UTF-8",getAssets().open(path));
                }catch(Exception e){return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));}
            }
        });
        web.loadUrl(ORIGIN+"index.html");
        bound=bindService(new Intent(this,Deck.class).setAction("nyx.local"),this,BIND_AUTO_CREATE);
    }
    @Override public void onServiceConnected(ComponentName name,IBinder binder){
        deck=((Deck.Link)binder).get();deck.ui=this;deck.screen.setVideoTextureView(texture);initial();
    }
    @Override public void onServiceDisconnected(ComponentName name){deck=null;seen=-1;}
    void initial(){
        if(!ready || deck==null)return;
        try{
            event("state",deck.state(-1));seen=deck.rev;
            event("library",deck.vault.library());event("stats",deck.stats());event("ready",true);if(showInbox){showInbox=false;event("openInbox",true);}
        }catch(Exception e){event("toast","No se pudo restaurar la sesión");}
    }
    // A bounded, in-memory frame covers the gap while WebView recreates its surface.
    // It is never written to the library, gallery or saved instance state.
    private android.widget.ImageView curtain;
    private int resumeEpoch,baseColor=0xff100f19;
    private boolean transitions=true,wasStopped;
    private String capturedTrack="";
    private int capturedWidth,capturedHeight;
    private final Runnable clearCurtain=()->dropCurtain();
    private void dropCurtain(){
        ++resumeEpoch;main.removeCallbacks(clearCurtain);
        if(curtain==null)return;
        var view=curtain;curtain=null;
        view.animate().cancel();view.setImageDrawable(null);frame.removeView(view);
    }
    private void surface(boolean light,boolean animate){
        transitions=animate;
        int color=light?0xfff6f6f4:0xff100f19;
        if(color==baseColor)return;
        baseColor=color;frame.setBackgroundColor(color);web.setBackgroundColor(color);
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(color));
    }
    private void retainFrame(){
        dropCurtain();
        if(!ready||web==null||isFinishing()||isChangingConfigurations()||web.getWidth()<1||web.getHeight()<1)return;
        capturedTrack=deck==null?"":deck.current();
        capturedWidth=web.getWidth();capturedHeight=web.getHeight();
        curtain=new android.widget.ImageView(this);
        curtain.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
        curtain.setBackgroundColor(baseColor);
        curtain.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        curtain.setVisibility(View.INVISIBLE);
        // Skip form fields and video. The latter lives on a separate TextureView.
        if(texture.getVisibility()!=View.VISIBLE&&!web.onCheckIsTextEditor()){
            try{
                float scale=Math.min(1f,720f/Math.max(capturedWidth,capturedHeight));
                var bmp=android.graphics.Bitmap.createBitmap(Math.max(1,Math.round(scale*capturedWidth)),
                    Math.max(1,Math.round(scale*capturedHeight)),android.graphics.Bitmap.Config.RGB_565);
                var canvas=new android.graphics.Canvas(bmp);
                canvas.drawColor(baseColor);canvas.scale(scale,scale);web.draw(canvas);
                curtain.setImageBitmap(bmp);
            }catch(RuntimeException|OutOfMemoryError ignored){curtain.setImageDrawable(null);}
        }
        frame.addView(curtain,new FrameLayout.LayoutParams(-1,-1));
    }
    private void revealFrame(){
        if(curtain==null)return;
        if(!wasStopped||web==null||!ready){dropCurtain();return;}
        if(deck==null||!capturedTrack.equals(deck.current())||capturedWidth!=web.getWidth()||capturedHeight!=web.getHeight())
            curtain.setImageDrawable(null);
        int ticket=++resumeEpoch;
        main.postDelayed(clearCurtain,900);
        // Queue the barrier after the latest session update and wait for a composited frame.
        web.evaluateJavascript("void 0",value->{
            if(ticket!=resumeEpoch||!visible||curtain==null)return;
            web.postVisualStateCallback(ticket,new WebView.VisualStateCallback(){
                @Override public void onComplete(long requestId){
                    if(requestId!=resumeEpoch||!visible||curtain==null)return;
                    web.postOnAnimation(()->{
                        if(ticket!=resumeEpoch||!visible||curtain==null)return;
                        if(!transitions){dropCurtain();return;}
                        curtain.animate().alpha(0f).setDuration(180)
                            .withEndAction(()->{if(ticket==resumeEpoch)dropCurtain();}).start();
                    });
                }
            });
        });
    }
    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        if(curtain!=null && (level>=TRIM_MEMORY_BACKGROUND || level==TRIM_MEMORY_RUNNING_CRITICAL))
            curtain.setImageDrawable(null);
    }
    @Override public void onResume(){
        super.onResume();visible=true;
        if(web!=null)web.onResume();
        if(wasStopped)seen=-1;
        event("foreground",true);
        if(deck!=null){
            deck.backgroundVideo(false);deck.bubble.background(false);
            if(launchBubble){launchBubble=false;deck.bubble.enable(android.provider.Settings.canDrawOverlays(this));}
        }
        monitor(watching);main.removeCallbacks(tick);tick.run();revealFrame();wasStopped=false;mic.resume();
    }
    @Override public void onStop(){
        super.onStop();wasStopped=true;mic.cancel();hibi.finish();
        if(curtain!=null)curtain.setVisibility(View.VISIBLE);
        if(deck!=null&&!isChangingConfigurations()){deck.backgroundVideo(true);deck.bubble.background(true);}
    }
    @Override public void onPause(){
        mic.pause();visible=false;retainFrame();event("foreground",false);
        if(web!=null)web.onPause();
        monitor(watching);main.removeCallbacks(tick);super.onPause();
    }
    @Override public void onDestroy(){
        dropCurtain();importing.cancel();mic.cancel();hibi.stop();ready=false;main.removeCallbacksAndMessages(null);
        if(deck!=null){deck.ui=null;deck.screen.clearVideoTextureView(texture);}
        if(bound)unbindService(this);
        io.shutdownNow();frame.removeAllViews();if(web!=null)web.destroy();super.onDestroy();
    }
    @Override public void onBackPressed(){goBack();}
    void goBack(){if(!ready){moveTaskToBack(true);return;}web.evaluateJavascript("window.backNyx && window.backNyx()",val->{if(!"true".equals(val))moveTaskToBack(true);});}
    @Override public void event(String name,Object value){
        if(!ready || isDestroyed())return;
        String json=JSONObject.wrap(value) instanceof String?JSONObject.quote(value.toString()):String.valueOf(value);
        String script="window.receive && receive("+JSONObject.quote(name)+","+json+")";
        web.evaluateJavascript(script.replace("\u2028","\\u2028").replace("\u2029","\\u2029"),null);
    }
    final class Bridge {
        @JavascriptInterface public void send(String cmd,String json){
            main.post(()->{
                if(isDestroyed())return;
                try{
                    JSONObject a=new JSONObject(json);
                    if(cmd.equals("ready")){if(!ready)intro.reveal(web,a.optBoolean("motion",true));ready=true;applyTopInset();initial();return;}
                    if(deck==null){event("toast","El reproductor se está iniciando");return;}
                    switch(cmd){
                        case "importUrl" -> {
                            String url=PublicPlaylist.page(a.optString("id"));
                            if(url.isEmpty())network(cmd,a);
                            else importing.start(a,url.startsWith("https://music.apple.com/")?a.getString("id").split("[?#]",2)[0]:url);
                        }
                        case "cancelImport" -> importing.cancel();
                        case "search","collection","lyrics","feed","station","artistMeta" -> network(cmd,a);
                        case "bubble" -> {
                            if(a.optBoolean("on")&&!android.provider.Settings.canDrawOverlays(MainActivity.this)){
                                launchBubble=true;
                                startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
                            }else deck.bubble.enable(a.optBoolean("on"));
                        }
                        case "verseData" -> deck.verses.accept(a);
                        case "micModel" -> {
                            String lang="en".equals(a.optString("djLang"))?"en":"es";
                            boolean download=a.optBoolean("install");
                            io.execute(()->{
                                try{
                                    if(download)LocalDictation.install(getApplicationContext(),lang);
                                    String state=lang+(LocalDictation.ready(MainActivity.this,lang)?"-ready":"-missing");
                                    main.post(()->event("micModel",state));
                                }catch(Exception|LinkageError ex){main.post(()->event("micModel",lang+"-error"));}
                            });
                        }
                        case "listenHibi" -> {deck.radio.silence();hibi.finish();mic.listen(a.optBoolean("system"),a.optString("djLang"),a.optBoolean("androidVoice"));}
                        case "hibi" -> {mic.cancel();hibi.request(a);}
                        case "leaveHibi" -> {mic.cancel();hibi.finish();}
                        case "hibiSettings" -> deck.radio.configure(a);
                        case "stopHibiRadio" -> {mic.cancel();hibi.stopRadio();hibi.finish();}
                        case "cancelHibi" -> {mic.cancel();hibi.stopRadio();hibi.finish();event("hibiStatus","Sesión cancelada");}
                        case "jsonShare" -> ShareExport.share(MainActivity.this,a);
                        case "meter" -> monitor(a.optBoolean("on"));
                        case "translate" -> translate(a);
                        case "translator" -> {
                            Intent translator=new Intent("android.intent.action.TRANSLATE").putExtra(Intent.EXTRA_TEXT,a.getString("text"));
                            try{startActivity(translator);}catch(ActivityNotFoundException absent){
                                startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,a.getString("text")),"Elegir traductor"));
                            }
                        }
                        case "stats" -> event("stats",deck.stats());
                        case "pick" -> {
                            int request=a.optInt("type");
                            lyricId=a.optString("id");
                            Intent open=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType(request==1?"audio/*":request==7?"image/*":request==6?"video/*":"*/*")
                                .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,request==1)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                            startActivityForResult(open,request);
                        }
                        case "export" -> {
                            export=a.getString("data");
                            startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json")
                                .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"NyxBox.json"),4);
                        }
                        case "forget" -> {deck.vault.forget(a.getString("id"));event("library",deck.vault.library());}
                        case "share" -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT,a.getString("text")),"Compartir"));
                        case "open" -> {
                            String url=a.getString("url");
                            if(Catalog.supported(url) || url.matches("https://unison\\.betterlyrics\\.org/(song|curator)/[a-zA-Z0-9_%-]{1,160}") || url.startsWith("https://github.com/Box-Hibi/NyxBox") ||
                                url.startsWith("https://vimeo.com/search?") || url.startsWith("https://www.dailymotion.com/search/") || url.startsWith("https://open.spotify.com/search/") || url.startsWith("https://music.apple.com/"))
                                startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));
                        }
                        case "output" -> startActivity(new Intent(android.provider.Settings.ACTION_SOUND_SETTINGS));
                        case "surface" -> surface(a.optBoolean("light"),a.optBoolean("motion",true));
                        case "texture" -> {
                            halo=a.optBoolean("halo");
                            if(a.optInt("w")<1){texture.setVisibility(View.GONE);break;}
                            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(a.getInt("w"),a.getInt("h"));
                            lp.leftMargin=a.getInt("x");lp.topMargin=a.getInt("y");
                            texture.setLayoutParams(lp);
                            android.graphics.Matrix matrix=new android.graphics.Matrix();
                            float ratio=(float)a.optDouble("aspect",1.77778)*lp.height/lp.width;
                            matrix.setScale(Math.max(1,ratio),Math.max(1,1/ratio),lp.width*.5f,lp.height*.5f);
                            texture.setTransform(matrix);
                            texture.animate().cancel();
                            if(texture.getVisibility()!=View.VISIBLE){texture.setAlpha(0f);texture.setVisibility(View.VISIBLE);}
                            texture.animate().alpha(a.optBoolean("show",true)?1f:.001f).setDuration(180).start();
                        }
                        default -> deck.command(cmd,a);
                    }
                }catch(Exception e){event("toast","No se pudo completar la acción");}
            });
        }
    }
    void translate(JSONObject args){
        String id=args.optString("id");
        java.util.concurrent.atomic.AtomicBoolean done=new java.util.concurrent.atomic.AtomicBoolean();
        java.util.function.Consumer<String> result=text->main.post(()->{
            if(!done.compareAndSet(false,true))return;
            try{event("translation",new JSONObject().put("id",id).put("text",text));}catch(Exception ignored){}
        });
        main.postDelayed(()->result.accept(""),12000);
        if(Build.VERSION.SDK_INT<31){result.accept("");return;}
        try{DeviceTranslation.run(this,args.optString("from"),args.optString("text"),result);}
        catch(Exception failure){result.accept("");}
    }
    Future<?> searchTask;
    void network(String cmd,JSONObject a){
        boolean interactive="search".equals(cmd) && a.optInt("token")>0;
        if(interactive && searchTask!=null)searchTask.cancel(true);
        var sent=new java.util.concurrent.atomic.AtomicBoolean(false);
        var work=io.submit(()->{
            JSONObject res=new JSONObject();
            try{
                res.put("token",a.optInt("token")).put("id",a.optString("id"));
                Object data=switch(cmd){
                    case "importUrl" -> Catalog.imported(a.getString("id"));
                    case "search" -> Catalog.search(a.getString("q").trim(),a.optString("src"),a.optString("kind"));
                    case "feed" -> MusicFeed.load(a.optString("area"));
                    case "station" -> MusicFeed.radio(a.getString("videoId"));
                    case "artistMeta" -> Catalog.artistMeta(a.getString("id"));
                    case "collection" -> a.optBoolean("artist")?MusicFeed.artistPage(a):a.has("browse")?MusicFeed.collection(a.getString("browse")):
                        Catalog.collection(a.getString("id"),a.optBoolean("artist"));
                    default -> LyricSearch.find(a);
                };
                res.put("data",data);
            }catch(Exception | LinkageError e){try{res.put("error",true);}catch(Exception ignored){}}
            main.post(()->{if(sent.compareAndSet(false,true))event(cmd,res);});
        });
        if(interactive)searchTask=work;
        main.postDelayed(()->{
            if(work.isCancelled() || !sent.compareAndSet(false,true))return;
            work.cancel(true);
            try{event(cmd,new JSONObject().put("token",a.optInt("token")).put("id",a.optString("id")).put("error",true));}catch(Exception ignored){}
        },cmd.equals("collection")?30000:interactive?12500:18000);
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==HibiMic.PERMISSION)mic.permission(results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED);
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK || data==null || deck==null)return;
        if(code==7){
            Uri uri=data.getData(); String purpose=lyricId;
            io.execute(()->{
                try{
                    var opts=new android.graphics.BitmapFactory.Options();
                    opts.inJustDecodeBounds=true;
                    try(var in=getContentResolver().openInputStream(uri)){android.graphics.BitmapFactory.decodeStream(in,null,opts);}
                    opts.inSampleSize=1;
                    while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>1600)opts.inSampleSize*=2;
                    opts.inJustDecodeBounds=false;
                    android.graphics.Bitmap bmp;
                    try(var in=getContentResolver().openInputStream(uri)){bmp=android.graphics.BitmapFactory.decodeStream(in,null,opts);}
                    int side=Math.min(bmp.getWidth(),bmp.getHeight()),size=Math.min(side,purpose.equals("avatar")?384:960);
                    var image=android.graphics.Bitmap.createScaledBitmap(android.graphics.Bitmap.createBitmap(bmp,(bmp.getWidth()-side)/2,(bmp.getHeight()-side)/2,side,side),size,size,true);
                    String name=java.util.UUID.randomUUID()+".jpg";
                    File dir=new File(getFilesDir(),"pictures");dir.mkdirs();
                    try(var out=new FileOutputStream(new File(dir,name))){if(!image.compress(android.graphics.Bitmap.CompressFormat.JPEG,92,out))throw new IOException();}
                    var msg=new JSONObject().put("id",purpose).put("url","pic/"+name);
                    main.post(()->event("picture",msg));
                }catch(Exception e){main.post(()->event("toast","No se pudo leer la imagen"));}
            });return;
        }
        if(code==6){
            if(deck.current().equals(lyricId))deck.watchLocal(data.getData());
            else event("toast","La canción ha cambiado. Vuelve a elegir el vídeo.");
            return;
        }
        Vault vault=deck.vault;
        if(code==1)event("toast","Leyendo tu música…");
        io.execute(()->{
            try{
                if(code==1){
                    ClipData clip=data.getClipData();
                    int total=clip==null?1:clip.getItemCount(),success=0;
                    for(int i=0;i<total;i++){
                        try{vault.add(clip==null?data.getData():clip.getItemAt(i).getUri());success++;}catch(Exception ignored){}
                    }
                    String msg=success+" de "+total+" archivos añadidos";
                    JSONArray arr=vault.library();
                    main.post(()->{event("library",arr);event("toast",msg);});
                }else if(code==4){
                    try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
                        out.write(export.getBytes(StandardCharsets.UTF_8));
                    }
                    main.post(()->event("toast","Copia guardada"));
                }else{
                    String content=Catalog.text(getContentResolver().openInputStream(data.getData()),code==2?300000:code==8?500000:6000000);
                    JSONObject doc=new JSONObject().put("text",content).put("id",lyricId);
                    main.post(()->event(code==2?"lrc":code==5?"csv":code==8?"receivedJson":"import",doc));
                }
            }catch(Exception e){main.post(()->event("toast","No se pudo leer o guardar el archivo"));}
        });
    }
}
