package io.github.boxhibi.nyxbox;

import android.content.Context;
import android.media.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.*;
import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;

/** Optional, single utterance. The only network operation here is explicit model installation. */
final class LocalDictation {
    private static final AtomicBoolean installing=new AtomicBoolean();
    private static String model(String lang){return "vosk-model-small-"+("en".equals(lang)?"en-us-0.15":"es-0.42");}
    static File path(Context c,String lang){return new File(c.getNoBackupFilesDir(),model(lang));}
    static boolean ready(Context c,String lang){return new File(path(c,lang),"am/final.mdl").isFile();}
    private static void discard(File f){
        File[] files=f.listFiles();
        if(files!=null)for(File x:files)discard(x);
        f.delete();
    }
    static void install(Context c,String lang)throws Exception {
        if(ready(c,lang))return;
        var conn=Catalog.open("https://alphacephei.com/vosk/models/"+model(lang)+".zip");
        conn.setReadTimeout(20000);
        try(var source=conn.getInputStream()){installFrom(c,lang,source);}
        finally{conn.disconnect();}
    }
    static void installFrom(Context c,String lang,InputStream source)throws Exception {
        if(!installing.compareAndSet(false,true))throw new IOException();
        File base=c.getNoBackupFilesDir(),zip=new File(base,"dictation.zip"),tmp=new File(base,"speech-part");
        try{
            discard(tmp);
            String name=model(lang);
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            byte[] b=new byte[32768];int n,total=0;
            try(var out=new FileOutputStream(zip)){
                while((n=source.read(b))!=-1){
                    if(Thread.currentThread().isInterrupted()||(total+=n)>65000000)throw new IOException();
                    out.write(b,0,n);digest.update(b,0,n);
                }
            }
            String expected="en".equals(lang)?"30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498":"09b239888f633ef2f0b4e09736e3d9936acfd810bc65d53fad45261762c6511f";
            StringBuilder hex=new StringBuilder();
            for(byte x:digest.digest())hex.append(String.format(Locale.ROOT,"%02x",x&255));
            if(!expected.contentEquals(hex))throw new IOException();
            total=0;
            try(var in=new ZipInputStream(new BufferedInputStream(new FileInputStream(zip)))){
                ZipEntry entry;
                while((entry=in.getNextEntry())!=null){
                    if(entry.isDirectory()||!entry.getName().startsWith(name+"/"))continue;
                    File dest=new File(tmp,entry.getName().substring(name.length()+1));
                    if(!dest.getCanonicalPath().startsWith(tmp.getCanonicalPath()+File.separator))throw new IOException();
                    dest.getParentFile().mkdirs();
                    try(var out=new FileOutputStream(dest)){
                        while((n=in.read(b))!=-1){
                            if(Thread.currentThread().isInterrupted()||(total+=n)>160000000)throw new IOException();
                            out.write(b,0,n);
                        }
                    }
                }
            }
            if(!new File(tmp,"am/final.mdl").isFile()||!tmp.renameTo(path(c,lang)))throw new IOException();
        }finally{zip.delete();discard(tmp);installing.set(false);}
    }
    static void tone(Context c,String name){
        MediaPlayer p=new MediaPlayer();
        try{
            HibiClips.attach(c,p,"air/"+name+".wav");
            p.setVolume(.45f,.45f);
            p.setOnCompletionListener(MediaPlayer::release);
            p.setOnErrorListener((v,w,e)->{v.release();return true;});
            p.setOnPreparedListener(MediaPlayer::start);
            p.prepareAsync();
        }catch(Exception e){p.release();}
    }
    volatile boolean cancelled;
    String listen(Context c,String lang,Runnable ready)throws Exception{
        try(Model m=new Model(path(c,lang).getAbsolutePath());Recognizer rec=new Recognizer(m,16000f)){
            if(cancelled)return "";
            int mono=AudioFormat.CHANNEL_IN_MONO,pcm=AudioFormat.ENCODING_PCM_16BIT;
            int size=Math.max(8192,AudioRecord.getMinBufferSize(16000,mono,pcm));
            AudioRecord audio=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,mono,pcm,size);
            try{
                if(cancelled)return "";
                ready.run();Thread.sleep(270);
                if(cancelled)return "";
                audio.startRecording();
                short[] buf=new short[1600];
                for(int i=0;i<90&&!cancelled;i++){
                    int n=audio.read(buf,0,buf.length);
                    if(n<=0)throw new IOException();
                    if(rec.acceptWaveForm(buf,n)){
                        String s=new JSONObject(rec.getResult()).optString("text").trim();
                        if(!s.isEmpty())return s;
                    }
                }
                return cancelled?"":new JSONObject(rec.getFinalResult()).optString("text").trim();
            }finally{audio.release();}
        }
    }
}
