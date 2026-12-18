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
    boolean ready,visible,bound;
    int topInset;
    void applyTopInset(){
        if(ready)event("inset",Math.round(topInset/getResources().getDisplayMetrics().density));
    }
    String export="",lyricId="";
    int seen=-1;
    final Runnable tick=new Runnable(){
        public void run(){
            if(!visible)return;
            if(deck!=null && ready){
                try{event("state",deck.state(seen));seen=deck.rev;}catch(Exception ignored){}
            }
            main.postDelayed(this,450);
        }
    };
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        frame=new FrameLayout(this);
        frame.setBackgroundColor(Color.BLACK);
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
                    if(path.matches("art/[0-9a-f-]{36}\\.jpg")) return new WebResourceResponse("image/jpeg",null,
                        new FileInputStream(new File(getFilesDir(),"tracks/"+path.substring(4))));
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
        deck=((Deck.Link)binder).get();deck.ui=this;deck.player.setVideoTextureView(texture);initial();
    }
    @Override public void onServiceDisconnected(ComponentName name){deck=null;seen=-1;}
    void initial(){
        if(!ready || deck==null)return;
        try{
            event("state",deck.state(-1));seen=deck.rev;
            event("library",deck.vault.library());event("stats",deck.stats());event("ready",true);
        }catch(Exception e){event("toast","No se pudo restaurar la sesión");}
    }
    @Override public void onResume(){super.onResume();visible=true;main.removeCallbacks(tick);tick.run();}
    @Override public void onPause(){visible=false;main.removeCallbacks(tick);super.onPause();}
    @Override public void onDestroy(){
        ready=false;main.removeCallbacksAndMessages(null);
        if(deck!=null){deck.ui=null;deck.player.clearVideoTextureView(texture);}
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
                        case "search","collection","lyrics","feed","station","artistMeta" -> network(cmd,a);
                        case "stats" -> event("stats",deck.stats());
                        case "pick" -> {
                            int request=a.optInt("type");
                            lyricId=a.optString("id");
                            Intent open=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType(request==1?"audio/*":"*/*")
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
                            if(Catalog.supported(url) || url.startsWith("https://github.com/Box-Hibi/NyxBox") ||
                                url.startsWith("https://open.spotify.com/search/") || url.startsWith("https://music.apple.com/"))
                                startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));
                        }
                        case "output" -> startActivity(new Intent(android.provider.Settings.ACTION_SOUND_SETTINGS));
                        case "texture" -> {
                            if(a.optInt("w")<1){texture.setVisibility(View.GONE);break;}
                            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(a.getInt("w"),a.getInt("h"));
                            lp.leftMargin=a.getInt("x");lp.topMargin=a.getInt("y");
                            texture.setLayoutParams(lp);texture.setVisibility(View.VISIBLE);
                        }
                        default -> deck.command(cmd,a);
                    }
                }catch(Exception e){event("toast","No se pudo completar la acción");}
            });
        }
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
                    case "search" -> Catalog.search(a.getString("q").trim(),a.optString("src"),a.optString("kind"));
                    case "feed" -> MusicFeed.load(a.optString("area"));
                    case "station" -> MusicFeed.radio(a.getString("videoId"));
                    case "artistMeta" -> Catalog.artistMeta(a.getString("id"));
                    case "collection" -> a.optBoolean("artist")?MusicFeed.artistPage(a):a.has("browse")?MusicFeed.collection(a.getString("browse")):
                        Catalog.collection(a.getString("id"),a.optBoolean("artist"));
                    default -> Catalog.lyrics(a.getString("title"),a.optString("artist"),a.optLong("duration"));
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
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK || data==null || deck==null)return;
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
                    String content=Catalog.text(getContentResolver().openInputStream(data.getData()),code==2?300000:6000000);
                    JSONObject doc=new JSONObject().put("text",content).put("id",lyricId);
                    main.post(()->event(code==2?"lrc":code==5?"csv":"import",doc));
                }
            }catch(Exception e){main.post(()->event("toast","No se pudo leer o guardar el archivo"));}
        });
    }
}
