package io.github.boxhibi.nyxbox;

import android.content.*;
import android.graphics.*;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.provider.OpenableColumns;
import java.io.*;
import java.net.HttpURLConnection;
import java.nio.*;
import java.nio.file.Files;
import java.util.*;
import org.json.*;

/** Local files only enter the vault through Android's document picker. */
final class Vault {
    final Context app;
    final File root;
    final SharedPreferences prefs;
    Vault(Context context){
        app=context.getApplicationContext();
        root=new File(app.getFilesDir(),"tracks"); root.mkdirs();
        prefs=app.getSharedPreferences("vault",0);
    }
    static String key(String id){return UUID.nameUUIDFromBytes(id.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();}
    File audio(String id){return new File(root,key(id)+".audio");}
    File art(String id){return new File(root,key(id)+".jpg");}
    Uri local(String id) throws IOException {
        if(id.matches("demo:[012]")) return Uri.fromFile(render(id));
        if(audio(id).isFile()) return Uri.fromFile(audio(id));
        if(id.startsWith("content://") && prefs.contains(id)) return Uri.parse(id);
        return null;
    }
    JSONArray library(){
        JSONArray out=new JSONArray();
        for(Object value:prefs.getAll().values()) try{
            JSONObject t=new JSONObject((String)value);
            if(t.optString("id").startsWith("content://") || audio(t.getString("id")).isFile()) out.put(t);
        }catch(Exception ignored){}
        return out;
    }
    void forget(String id){
        prefs.edit().remove(id).apply();
        if(id.startsWith("content://")) try{app.getContentResolver().releasePersistableUriPermission(Uri.parse(id),Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
        if(!id.startsWith("demo:")) {audio(id).delete();art(id).delete();}
    }
    void add(Uri uri) throws Exception {
        var cr=app.getContentResolver();
        cr.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
        String id=uri.toString(),name="Audio";
        try(var cursor=cr.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(cursor!=null && cursor.moveToFirst()) name=cursor.getString(0);
        }
        JSONObject t=new JSONObject().put("id",id).put("kind","song").put("source","Local")
            .put("title",name.replaceFirst("\\.[^.]+$","")).put("artist","Mi dispositivo");
        MediaMetadataRetriever m=new MediaMetadataRetriever();
        try{
            m.setDataSource(app,uri);
            String title=m.extractMetadata(7),artist=m.extractMetadata(2),album=m.extractMetadata(1);
            if(title!=null && !title.isEmpty()) t.put("title",title);
            if(artist!=null && !artist.isEmpty()) t.put("artist",artist);
            if(album!=null) t.put("album",album);
            t.put("duration",Long.parseLong(m.extractMetadata(9))/1000);
            byte[] bytes=m.getEmbeddedPicture();
            if(bytes!=null && bytes.length<12000000) {
                BitmapFactory.Options op=new BitmapFactory.Options();
                op.inJustDecodeBounds=true;
                BitmapFactory.decodeByteArray(bytes,0,bytes.length,op);
                op.inSampleSize=Math.max(1,Math.max(op.outWidth,op.outHeight)/650);op.inJustDecodeBounds=false;
                Bitmap bmp=BitmapFactory.decodeByteArray(bytes,0,bytes.length,op);
                if(bmp!=null)try(FileOutputStream file=new FileOutputStream(art(id))){
                    bmp.compress(Bitmap.CompressFormat.JPEG,88,file);
                    t.put("cover","art/"+key(id)+".jpg");
                }
            }
        }catch(Exception ignored){}finally{m.release();}
        prefs.edit().putString(id,t.toString()).apply();
    }
    void download(JSONObject song,boolean low) throws Exception {
        String id=song.getString("id");
        if(!Catalog.supported(id) || audio(id).isFile()) return;
        Catalog.Source stream=Catalog.resolve(id,low,false);
        File tmp=new File(root,key(id)+".part");
        HttpURLConnection c=Catalog.open(stream.url);
        try {
            if(c.getResponseCode()/100!=2 || String.valueOf(c.getContentType()).contains("text/")) throw new IOException();
            long size=0;
            try(InputStream in=c.getInputStream();OutputStream out=new BufferedOutputStream(new FileOutputStream(tmp))){
                byte[] buf=new byte[32768];int n;
                while((n=in.read(buf))!=-1){
                    size+=n;
                    if(size>350000000 || Thread.interrupted()) throw new IOException();
                    out.write(buf,0,n);
                }
            }
            if(size<1024 || (c.getContentLengthLong()>0 && c.getContentLengthLong()!=size)) throw new IOException();
            Files.move(tmp.toPath(),audio(id).toPath());
            song.put("downloaded",true).put("bytes",size);
            prefs.edit().putString(id,song.toString()).apply();
        } finally {tmp.delete();c.disconnect();}
    }

    // Three small instrumental studies, synthesized locally once. 16 bars in 4/4.
    static final int RATE=22050;
    static final int[][] PROGRESSION={{0,-5,-3,-7},{0,3,7,5},{0,-2,-5,-7}};
    static double hz(int n){return 440*Math.pow(2,(n-69)/12.0);}
    static void note(float[] mix,double start,double len,double freq,double amp,double decay,double timbre){
        int from=(int)(start*RATE),dur=(int)(len*RATE);
        double step=2*Math.PI*freq/RATE,env=amp,fall=Math.exp(-decay/RATE);
        // Each partial is a two-sample oscillator. No trigonometry in the inner loop.
        double sa=2*Math.cos(step),sb=2*Math.cos(step*2.003),sc=2*Math.cos(3*step);
        double a=0,b=0,c=0,pa=-Math.sin(step),pb=-Math.sin(step*2.003),pc=-Math.sin(3*step);
        for(int i=0;i<dur && from+i<mix.length;i++){
            mix[from+i]+=env*Math.min(1,i/130.0)*Math.min(1,(dur-i)/700.0)*(a+timbre*b+.13*c);
            double na=sa*a-pa,nb=sb*b-pb,nc=sc*c-pc;
            pa=a;pb=b;pc=c;a=na;b=nb;c=nc;
            env*=fall;
        }
    }
    synchronized File render(String id) throws IOException {
        File target=audio(id);
        if(target.isFile()) return target;
        int k=id.charAt(5)-'0';
        double b=60.0/new int[]{96,80,120}[k];
        int samples=(int)(64*b*RATE);
        float[] mix=new float[samples];
        Random random=new Random(k+730);
        int[] melody={12,19,22,26,24,19,15,22,19,14,12,10,15,19,14,7};
        for(int bar=0;bar<16;bar++){
            int root=45+k*2+PROGRESSION[k][bar%4];
            double t=bar*4*b;
            for(int n:new int[]{12,15,19,22,26}) note(mix,t+(n-12)*.007,4.2*b,hz(root+n),.055,1.15,.28);
            note(mix,t,b*2.7,hz(root-12),.24,.9,.25);
            note(mix,t+2.75*b,b*1.15,hz(root-5),.14,1.5,.25);
            for(int i=0;i<8;i++){
                double time=t+i*.5*b;
                if(random.nextFloat()<.58 || i==0){
                    int p=melody[(bar*3+i+3*k)%16]+(bar>=8 && bar<12?12:0);
                    note(mix,time,1.7*b,hz(root+p),.115,4,.35);
                    note(mix,time+.75*b,1.4*b,hz(root+p),.036,4,.25);
                }
                if(bar<2 || bar==15) continue;
                boolean kick=i==0 || i==(k==2?4:5);
                boolean snap=i==2 || i==6;
                int start=(int)(time*RATE);
                for(int j=0;j<RATE*.21 && start+j<samples;j++){
                    double s=j/(double)RATE;
                    mix[start+j]+=(kick?.43*Math.sin(314*s+12*(1-Math.exp(-40*s)))*Math.exp(-18*s):0)
                        +(random.nextFloat()-.5)*(snap?.31:.09)*Math.exp(-(snap?27:95)*s);
                }
            }
        }
        ByteBuffer wav=ByteBuffer.allocate(samples*2+44).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes()).putInt(samples*2+36).put("WAVEfmt ".getBytes()).putInt(16)
            .putShort((short)1).putShort((short)1).putInt(RATE).putInt(RATE*2).putShort((short)2)
            .putShort((short)16).put("data".getBytes()).putInt(samples*2);
        for(int i=0;i<samples;i++) wav.putShort((short)(31000*Math.tanh(1.7*mix[i])*Math.min(1,(samples-i)/(RATE*1.7))));
        File tmp=new File(root,key(id)+".tmp");
        Files.write(tmp.toPath(),wav.array());
        Files.move(tmp.toPath(),target.toPath());
        return target;
    }
}
