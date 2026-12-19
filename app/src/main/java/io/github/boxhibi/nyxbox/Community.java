package io.github.boxhibi.nyxbox;

import android.content.*;
import android.net.Uri;
import android.util.Base64;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import org.json.*;

final class Community {
    static final String SERVER="https://discord.gg/4eFGkYukW4";
    static final String REPO="https://github.com/Box-Hibi/NyxBox/tree/main/themes";
    static final String CATALOG="https://raw.githubusercontent.com/Box-Hibi/NyxBox/main/themes/catalog.json";
    static final String REDIRECT="io.github.boxhibi.nyxbox://discord/callback";
    final MainActivity h;
    Community(MainActivity host){h=host;}
    SharedPreferences prefs(){return h.getSharedPreferences("community",0);}
    String id(){return h.getString(R.string.discord_client_id);}
    void toast(String s){h.main.post(()->h.event("toast",s));}
    void open(String which){h.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(which.equals("server")?SERVER:REPO)));}
    void share(JSONObject args)throws Exception{
        var data=args.getJSONObject("data");
        if(!"nyx-playlist-1".equals(data.optString("format"))&&!"nyx-theme-1".equals(data.optString("format")))return;
        byte[] bytes=data.toString().getBytes(StandardCharsets.UTF_8);
        if(bytes.length>500000){toast("La selección es demasiado grande.");return;}
        File dir=new File(h.getCacheDir(),"shared");dir.mkdirs();
        File[] old=dir.listFiles();
        if(old!=null)for(File f:old)if(System.currentTimeMillis()-f.lastModified()>86400000)f.delete();
        File file=File.createTempFile("NyxBox-",".json",dir);
        try(FileOutputStream out=new FileOutputStream(file)){out.write(bytes);}
        Uri uri=Uri.parse("content://"+h.getPackageName()+".share/"+file.getName());
        Intent send=new Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM,uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newUri(h.getContentResolver(),"NyxBox",uri));
        if(args.optBoolean("discord")){
            send.setPackage("com.discord");
            if(send.resolveActivity(h.getPackageManager())!=null){h.startActivity(send);return;}
            send.setPackage(null);
        }
        h.startActivity(Intent.createChooser(send,"Compartir con…"));
    }
    static String request(String url,String token,String form)throws Exception{
        var c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(6500);c.setReadTimeout(8500);c.setInstanceFollowRedirects(false);
        try{
            if(token!=null)c.setRequestProperty("Authorization","Bearer "+token);
            if(form!=null){
                c.setRequestMethod("POST");c.setDoOutput(true);
                c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");
                try(var out=c.getOutputStream()){out.write(form.getBytes(StandardCharsets.UTF_8));}
            }
            if(c.getResponseCode()!=200)throw new IOException();
            try(var in=c.getInputStream()){return Catalog.text(in,180000);}
        }finally{c.disconnect();}
    }
    void themes(){
        h.io.execute(()->{
            try{
                var data=new JSONObject(request(CATALOG,null,null));
                h.main.post(()->h.event("themes",data));
            }catch(Exception ignored){h.main.post(()->h.event("themes",new JSONObject()));}
        });
    }
    static String url64(byte[] bytes){return Base64.encodeToString(bytes,Base64.URL_SAFE|Base64.NO_PADDING|Base64.NO_WRAP);}
    static String random(){byte[] buf=new byte[32];new SecureRandom().nextBytes(buf);return url64(buf);}
    void login()throws Exception{
        if(!id().matches("[0-9]{16,21}")){toast("Falta configurar el ID público de Discord.");return;}
        String state=random(),proof=random();
        prefs().edit().putString("state",state).putString("proof",proof).putLong("until",System.currentTimeMillis()+300000).apply();
        var url=Uri.parse("https://discord.com/oauth2/authorize").buildUpon().appendQueryParameter("client_id",id())
            .appendQueryParameter("response_type","code").appendQueryParameter("scope","identify")
            .appendQueryParameter("redirect_uri",REDIRECT).appendQueryParameter("state",state)
            .appendQueryParameter("code_challenge_method","S256").appendQueryParameter("code_challenge",url64(MessageDigest.getInstance("SHA-256").digest(proof.getBytes(StandardCharsets.US_ASCII)))).build();
        h.startActivity(new Intent(Intent.ACTION_VIEW,url));
    }
    void callback(Intent i){
        Uri uri=i==null?null:i.getData();
        if(uri==null||!uri.isHierarchical()||!REDIRECT.equals(uri.buildUpon().clearQuery().fragment(null).build().toString()))return;
        String state=prefs().getString("state",""),proof=prefs().getString("proof","");
        if(state.isEmpty()||!state.equals(uri.getQueryParameter("state"))||prefs().getLong("until",0)<System.currentTimeMillis())return;
        prefs().edit().remove("state").remove("proof").remove("until").apply();
        String code=uri.getQueryParameter("code");if(code==null)return;
        h.io.execute(()->{
            try{
                String body="client_id="+id()+"&grant_type=authorization_code&code="+Uri.encode(code)+"&redirect_uri="+Uri.encode(REDIRECT)+"&code_verifier="+proof;
                var token=new JSONObject(request("https://discord.com/api/v10/oauth2/token",null,body));
                var me=new JSONObject(request("https://discord.com/api/v10/users/@me",token.getString("access_token"),null));
                String name=me.isNull("global_name")?me.getString("username"):me.getString("global_name");
                prefs().edit().putString("name",name).apply();h.main.post(this::profile);
            }catch(Exception ignored){toast("No se pudo vincular Discord.");}
        });
    }
    void profile(){
        try{h.event("profileLink",new JSONObject().put("name",prefs().getString("name",""))
            .put("configured",id().matches("[0-9]{16,21}")).put("presence",prefs().getBoolean("presence",false)));}catch(Exception ignored){}
    }
    void logout(){prefs().edit().clear().apply();if(h.deck!=null)h.deck.presence.update();profile();}
    void presence(boolean enabled){
        if(enabled&&!h.deck.presence.available()){toast("Rich Presence requiere el ID y el SDK de Discord.");return;}
        prefs().edit().putBoolean("presence",enabled).apply();h.deck.presence.update();profile();
    }
}
