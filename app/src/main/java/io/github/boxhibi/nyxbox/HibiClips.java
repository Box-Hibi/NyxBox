package io.github.boxhibi.nyxbox;

import android.content.Context;
import android.media.MediaPlayer;
import java.io.File;
import org.json.JSONObject;

/** Short PCM spots travel in the APK. The cursor survives process restarts. */
final class HibiClips {
    private static JSONObject bank;
    private final String asset;
    final String caption;
    final File file;
    HibiClips(File audio,String words){file=audio;caption=words;asset=null;}
    private HibiClips(String path,String words){asset=path;caption=words;file=null;}
    static synchronized HibiClips take(Context c,String lang,String group)throws Exception {
        if(bank==null)bank=new JSONObject(Dora.read(c.getAssets(),"air/index.json"));
        String locale="en".equals(lang)?"en":"es";
        var captions=bank.getJSONObject(locale).getJSONArray(group);
        var prefs=c.getSharedPreferences("hibi",0);
        String key="spot-"+locale+"-"+group;
        int cursor=Math.floorMod(prefs.getInt(key,0),captions.length());
        prefs.edit().putInt(key,(cursor+1)%captions.length()).apply();
        return new HibiClips("air/"+locale+"-"+group+"-"+cursor+".wav",captions.getString(cursor));
    }
    void attach(Context c,MediaPlayer p)throws Exception {
        if(file!=null)p.setDataSource(file.getAbsolutePath());
        else attach(c,p,asset);
    }
    static void attach(Context c,MediaPlayer p,String asset)throws Exception {
        try(var fd=c.getAssets().openFd(asset)){
            p.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
        }
    }
}
