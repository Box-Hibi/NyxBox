package io.github.boxhibi.nyxbox;

import android.net.Uri;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;
import org.jsoup.Jsoup;
import org.jsoup.parser.Parser;

/** Prefer a timed match to this recording. Never send a local file path or history. */
final class LyricSearch {
    private static final ExecutorService workers=Executors.newFixedThreadPool(3);
    private static JSONObject read(String url)throws Exception{
        var conn=Catalog.open(url);
        conn.setConnectTimeout(2800);conn.setReadTimeout(3500);
        conn.setRequestProperty("User-Agent","NyxBox/1.9.1 (https://github.com/Box-Hibi/NyxBox)");
        try{return new JSONObject(Catalog.text(conn.getInputStream(),1500000));}
        finally{conn.disconnect();}
    }
    static boolean same(String wanted,String found){
        String a=HibiWords.clean(wanted),b=HibiWords.clean(found);
        return a.isEmpty()?wanted.equalsIgnoreCase(found):a.equals(b)||HibiWords.artistIs(a,found)||HibiWords.artistIs(b,wanted);
    }
    private static long millis(String raw){
        try{
            if(raw.endsWith("ms"))return Math.round(Double.parseDouble(raw.substring(0,raw.length()-2)));
            double seconds=0;
            for(String part:raw.replaceFirst("s$","").split(":"))seconds=seconds*60+Double.parseDouble(part);
            return seconds>=0&&seconds<86400?Math.round(seconds*1000):-1;
        }catch(Exception ignored){return -1;}
    }
    private static String stamp(long ms){
        return String.format(Locale.ROOT,"%02d:%02d.%03d",ms/60000,ms/1000%60,ms%1000);
    }
    static String ttml(String text,long duration){
        var xml=Jsoup.parse(text,"",Parser.xmlParser());
        StringBuilder out=new StringBuilder();
        for(var p:xml.select("p[begin]")){
            long start=millis(p.attr("begin"));
            if(start<0||p.text().isEmpty())continue;
            if(duration>0&&start>duration*1000+2000)return "";
            out.append('[').append(stamp(start)).append(']');
            var parts=p.select("span[begin]");
            StringBuilder words=new StringBuilder(),plain=new StringBuilder();
            for(var s:parts){
                long begin=millis(s.attr("begin")),end=millis(s.attr("end"));
                if(begin<0||s.text().isEmpty())continue;
                if(plain.length()>0){plain.append(' ');words.append(' ');}
                plain.append(s.text());words.append('<').append(stamp(begin)).append('>').append(s.text());
                if(end>begin)words.append('<').append(stamp(end)).append('>');
            }
            out.append(p.text().contentEquals(plain)?words:p.text()).append('\n');
            if(out.length()>240000)return "";
        }
        return out.toString().trim();
    }
    private static JSONObject unison(String video,String title,String artist,long duration)throws Exception {
        String query=video.isEmpty()?"song="+Uri.encode(title)+"&artist="+Uri.encode(artist):"v="+video;
        var data=read("https://unison.betterlyrics.org/lyrics?"+query).getJSONObject("data");
        String id=data.getString("videoId");
        if(!id.matches("[a-zA-Z0-9_-]{11}"))return null;
        if(!id.equals(video)&&(!same(title,data.optString("song"))||!same(artist,data.optString("artist"))))return null;
        String body=data.getString("lyrics");
        if("ttml".equalsIgnoreCase(data.optString("format")))body=ttml(body,duration);
        if(body.trim().isEmpty()||body.length()>240000)return null;
        var user=data.getJSONObject("submitter");
        return result(body,"Unison").put("videoId",id).put("keyId",user.getString("keyId"))
            .put("displayName",user.getString("displayName"));
    }
    private static JSONObject result(String text,String source)throws Exception {
        return new JSONObject().put("text",text).put("provider",source);
    }
    static JSONObject find(JSONObject t)throws Exception{
        String id=t.optString("id"),artist=t.optString("artist").trim(),title=Titles.compact(t.optString("title"),artist);
        String v=Catalog.supported(id)?Uri.parse(id).getQueryParameter("v"):null;
        String video=v!=null&&v.matches("[_a-zA-Z0-9-]{11}")?v:"";
        long duration=t.optLong("duration");
        var batch=new ExecutorCompletionService<JSONObject>(workers);
        List<Future<JSONObject>> pending=new ArrayList<>();
        boolean tags=!title.isEmpty()&&!artist.isEmpty();
        if(tags)pending.add(batch.submit(()->result(Catalog.lyrics(title,artist,duration),"LRCLIB")));
        if(tags||!video.isEmpty())pending.add(batch.submit(()->unison(video,title,artist,duration)));
        if(!video.isEmpty())pending.add(batch.submit(()->result(MusicFeed.words(t),"YouTube Music")));
        JSONObject plain=null;
        long end=System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(6800);
        try{
            for(int i=0;i<pending.size();i++){
                var f=batch.poll(Math.max(0,end-System.nanoTime()),TimeUnit.NANOSECONDS);
                if(f==null)break;
                try{
                    var hit=f.get();
                    if(hit==null)continue;
                    String text=hit.optString("text");
                    if(text.trim().isEmpty()||text.length()>240000)continue;
                    if(java.util.regex.Pattern.compile("\\[\\d{1,3}:\\d\\d").matcher(text).find())return hit;
                    if(plain==null)plain=hit;
                    end=Math.min(end,System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(2400));
                }catch(ExecutionException e){/* Another source may still have a match. */}
            }
        }finally{for(var f:pending)f.cancel(true);}
        if(plain!=null)return plain;
        if(tags)try{
            String body=read("https://api.lyrics.ovh/v1/"+Uri.encode(artist)+"/"+Uri.encode(title)).getString("lyrics");
            if(body.length()<=240000)return result(body,"lyrics.ovh");
        }catch(Exception ignored){}
        return new JSONObject();
    }
}
