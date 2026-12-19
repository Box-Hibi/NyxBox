package io.github.boxhibi.nyxbox;

import android.content.*;
import android.net.Uri;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

final class ShareExport {
    static void share(MainActivity h,JSONObject args)throws Exception{
        var data=args.getJSONObject("data");
        if(!"nyx-playlist-1".equals(data.optString("format"))&&!"nyx-theme-1".equals(data.optString("format")))return;
        byte[] bytes=data.toString().getBytes(StandardCharsets.UTF_8);
        if(bytes.length>500000){h.event("toast","La selección es demasiado grande.");return;}
        File dir=new File(h.getCacheDir(),"shared");dir.mkdirs();
        File[] old=dir.listFiles();
        if(old!=null)for(File f:old)if(System.currentTimeMillis()-f.lastModified()>86400000)f.delete();
        File file=File.createTempFile("NyxBox-",".json",dir);
        try(FileOutputStream out=new FileOutputStream(file)){out.write(bytes);}
        Uri uri=Uri.parse("content://"+h.getPackageName()+".share/"+file.getName());
        Intent send=new Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM,uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newUri(h.getContentResolver(),"NyxBox",uri));
        h.startActivity(Intent.createChooser(send,"Compartir con…"));
    }
}
