package io.github.boxhibi.nyxbox;

import org.json.JSONObject;
final class Titles {
    static final String LABEL="(?:(?:official|oficial|music|musical|lyric[s]?|letra[s]?|audio|video|vídeo|visualizer|hd|4k|720p|1080p|con letra|en español)\\s*)+";
    static String compact(String title,String artist){
        String s=title.replaceAll("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\uFE0F\\u200D]"," ")
            .replaceAll("(?<!\\S)#[\\p{L}\\d_]+"," ").replaceAll("\\s+"," ").trim();
        String a=java.util.regex.Pattern.quote(artist.trim());
        if(!artist.isEmpty())s=s.replaceFirst("(?iu)^"+a+"\\s*[-–—|:]\\s*","")
            .replaceFirst("(?iu)\\s*[-–—|]\\s*"+a+"$","");
        s=s.replaceAll("(?iu)[\\[(【]\\s*"+LABEL+"[\\])】]"," ")
            .replaceFirst("(?iu)\\s+(?:[-–—|]\\s*)?"+LABEL+"$","")
            .replaceAll("\\s+"," ").replaceAll("[|–— -]+$","").trim();
        return s.isEmpty()?title:s;
    }
    static JSONObject clean(JSONObject t)throws Exception{
        if(!t.optString("id").startsWith("https:")||!"song".equals(t.optString("kind")))return t;
        JSONObject out=new JSONObject(t.toString());
        String original=t.optString("originalTitle",t.optString("title"));
        return out.put("originalTitle",original).put("title",compact(original,t.optString("artist")));
    }
}
