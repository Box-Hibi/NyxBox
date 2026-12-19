package io.github.boxhibi.nyxbox;

import ai.onnxruntime.*;
import android.content.Context;
import android.content.res.AssetManager;
import java.io.*;
import java.nio.*;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;

/** Kokoro-82M v1, Spanish voices ef_dora and em_alex. All inputs stay on this device. */
final class Dora {
    static String read(AssetManager assets,String name)throws Exception {
        try(InputStream in=assets.open(name);ByteArrayOutputStream b=new ByteArrayOutputStream()){
            byte[] buf=new byte[4096];int n;while((n=in.read(buf))>0)b.write(buf,0,n);
            return new String(b.toByteArray(),StandardCharsets.UTF_8);
        }
    }
    private static void readVoice(AssetManager assets,String name,int n,float[] style)throws Exception{
        try(var fd=assets.openFd(name+".bin");var stream=new FileInputStream(fd.getFileDescriptor())){
            var data=stream.getChannel().map(FileChannel.MapMode.READ_ONLY,fd.getStartOffset()+(n-1)*1024,1024);
            data.order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(style);
        }
    }
    static File greeting(Context context,String name,boolean personal)throws Exception{
        return synthesize(context,HibiVoice.line(name,"natural",personal?"taste":"",12,1));
    }
    static File synthesize(Context context,HibiVoice line)throws Exception{
        return synthesize(context,line,"dora");
    }
    static File synthesize(Context context,HibiVoice line,String voiceName)throws Exception{
        AssetManager a=context.getAssets();
        String speaker=switch(voiceName){case "pulso","alex"->voiceName;default->"dora";};
        String ipa=line.ipa;
        File out=new File(context.getCacheDir(),"hibi-"+UUID.nameUUIDFromBytes((speaker+"/"+ipa+"/"+line.speed).getBytes(StandardCharsets.UTF_8))+".wav");
        if(out.length()>12000)return out;
        JSONObject vocab=new JSONObject(read(a,"kokoconfig.json")).getJSONObject("vocab");
        long[] ids=new long[ipa.length()+2];int n=1;
        for(int i=0;i<ipa.length();i++){
            int token=vocab.optInt(ipa.substring(i,i+1),-1);
            if(token<0)throw new IOException("Fonema no disponible");
            ids[n++]=token;
        }
        if(n<2||n>510)throw new IOException("Duración de voz no válida");
        float[] style=new float[256];
        boolean pulso=speaker.equals("pulso");
        readVoice(a,pulso?"dora":speaker,n,style);
        if(pulso){
            // Keep most Spanish prosody, mix the timbre more strongly than the rhythm.
            float[] heart=new float[256];readVoice(a,"heart",n,heart);
            for(int i=0;i<256;i++){
                float weight=i<128?.58f:.30f;
                style[i]+=weight*(heart[i]-style[i]);
            }
        }
        OrtEnvironment env=OrtEnvironment.getEnvironment();
        try(var fd=a.openFd("model.onnx");var stream=new FileInputStream(fd.getFileDescriptor());
            var options=new OrtSession.SessionOptions()){
            options.setIntraOpNumThreads(2);options.setInterOpNumThreads(1);
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT);
            var model=stream.getChannel().map(FileChannel.MapMode.READ_ONLY,fd.getStartOffset(),fd.getLength());
            try(var session=env.createSession(model,options);
                var input=OnnxTensor.createTensor(env,new long[][]{Arrays.copyOf(ids,n+1)});
                var voice=OnnxTensor.createTensor(env,new float[][]{style});
                var rate=OnnxTensor.createTensor(env,new float[]{line.speed})){
                Map<String,OnnxTensor> args=new HashMap<>();
                args.put("input_ids",input);args.put("style",voice);args.put("speed",rate);
                try(var result=session.run(args)){
                    FloatBuffer pcm=((OnnxTensor)result.get(0)).getFloatBuffer();
                    int bytes=pcm.remaining()*2;
                    if(bytes<12000||bytes>1500000)throw new IOException("Voz incompleta");
                    ByteBuffer wave=ByteBuffer.allocate(bytes+44).order(ByteOrder.LITTLE_ENDIAN);
                    wave.putInt(0x46464952).putInt(bytes+36).putInt(0x45564157).putInt(0x20746d66)
                        .putInt(16).putShort((short)1).putShort((short)1).putInt(24000).putInt(48000)
                        .putShort((short)2).putShort((short)16).putInt(0x61746164).putInt(bytes);
                    while(pcm.hasRemaining()){
                        float sample=pcm.get();
                        if(!Float.isFinite(sample)||Math.abs(sample)>4)throw new IOException("Locución fuera de rango");
                        wave.putShort((short)(32767*Math.max(-1,Math.min(1,sample))));
                    }
                    File tmp=File.createTempFile("voice",".part",context.getCacheDir());
                    try{
                        try(var file=new FileOutputStream(tmp)){file.write(wave.array());}
                        if(!tmp.renameTo(out))throw new IOException();
                    }finally{tmp.delete();}
                }
            }
        }
        File[] cache=context.getCacheDir().listFiles((dir,name)->name.startsWith("hibi-")&&name.endsWith(".wav"));
        if(cache!=null&&cache.length>12){
            Arrays.sort(cache,Comparator.comparingLong(File::lastModified));
            for(int i=0;i<cache.length-12;i++)if(!cache[i].equals(out))cache[i].delete();
        }
        return out;
    }
}
