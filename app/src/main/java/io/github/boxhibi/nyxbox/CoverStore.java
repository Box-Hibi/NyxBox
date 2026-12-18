package io.github.boxhibi.nyxbox;

import android.graphics.*;
import android.net.Uri;
import java.io.*;
import java.util.concurrent.*;
import java.net.HttpURLConnection;
import java.util.Locale;

final class CoverStore {
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private Future<?> task;
    private String active="";
    String tint="";
    void stop(){io.shutdownNow();}
    void update(Deck deck){
        String id=deck.current();
        if(id.equals(active))return;
        active=id;tint="";
        if(task!=null)task.cancel(true);
        NowWidget.art=null;
        var prefs=deck.getSharedPreferences("widget",0);
        prefs.edit().remove("tint").remove("image").apply();
        if(id.isEmpty())return;
        Uri url=deck.player.getCurrentMediaItem().mediaMetadata.artworkUri;
        if(url==null)return;
        task=io.submit(()->{
            try{
                Bitmap image=read(url);
                if(image==null)return;
                String shade=accent(image);
                File cache=new File(deck.getCacheDir(),"widget.jpg");
                try(FileOutputStream out=new FileOutputStream(cache)){image.compress(Bitmap.CompressFormat.JPEG,90,out);}
                deck.main.post(()->{
                    if(!active.equals(id)||io.isShutdown())return;
                    tint=shade;NowWidget.art=image;
                    prefs.edit().putString("tint",tint).putString("image",cache.getAbsolutePath()).apply();
                    deck.changed();
                });
            }catch(Exception ignored){}
        });
    }
    private Bitmap read(Uri uri)throws Exception{
        HttpURLConnection c=null;
        try{
            InputStream stream;
            if("file".equals(uri.getScheme()))stream=new FileInputStream(uri.getPath());
            else{
                c=Catalog.open(uri.toString());
                if(c.getResponseCode()!=200)return null;
                stream=c.getInputStream();
            }
            try(stream;ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[8192];int n;
                while((n=stream.read(buf))>0){
                    if(out.size()+n>5000000||Thread.currentThread().isInterrupted())return null;
                    out.write(buf,0,n);
                }
                byte[] data=out.toByteArray();
                BitmapFactory.Options op=new BitmapFactory.Options();op.inJustDecodeBounds=true;
                BitmapFactory.decodeByteArray(data,0,data.length,op);
                op.inSampleSize=Math.max(1,Math.max(op.outHeight,op.outWidth)/240);op.inJustDecodeBounds=false;
                Bitmap bmp=BitmapFactory.decodeByteArray(data,0,data.length,op);
                if(bmp==null)return null;
                int side=Math.min(bmp.getWidth(),bmp.getHeight());
                return Bitmap.createScaledBitmap(Bitmap.createBitmap(bmp,(bmp.getWidth()-side)/2,(bmp.getHeight()-side)/2,side,side),192,192,true);
            }
        }finally{if(c!=null)c.disconnect();}
    }
    static String accent(Bitmap b){
        float[] hsv=new float[3],weight=new float[24],sat=new float[24];
        int best=0;
        for(int x=0;x<b.getWidth();x+=4)for(int y=0;y<b.getHeight();y+=4){
            Color.colorToHSV(b.getPixel(x,y),hsv);
            if(hsv[2]<.14||hsv[1]<.09)continue;
            int k=(int)(hsv[0]/15)%24;
            weight[k]+=hsv[1]*hsv[2];sat[k]+=hsv[1]*hsv[1]*hsv[2];
            if(weight[k]>weight[best])best=k;
        }
        if(weight[best]==0)return "#eeeeef";
        int color=Color.HSVToColor(new float[]{best*15+7,Math.min(.55f,sat[best]/weight[best]),1});
        return String.format(Locale.ROOT,"#%06x",color&0xffffff);
    }
}
