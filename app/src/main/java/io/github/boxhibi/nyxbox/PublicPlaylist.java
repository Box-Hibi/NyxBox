package io.github.boxhibi.nyxbox;

import org.json.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;

/** Only public catalog metadata. Untrusted links never go to the stream resolver. */
final class PublicPlaylist {
    static final Pattern SPOT=Pattern.compile("/(?:intl-[a-z]{2}/)?(?:embed/)?playlist/([0-9A-Za-z]{22})/?");
    static final Pattern APPLE=Pattern.compile("/([a-zA-Z]{2})/playlist/(?:[^/]+/)?(pl\\.[A-Za-z0-9_-]{5,100})/?");
    static String page(String input){
        try{
            URI u=URI.create(input);
            if(!"https".equals(u.getScheme())||u.getRawUserInfo()!=null||u.getPort()!=-1||input.length()>2048)return "";
            Matcher m=SPOT.matcher(u.getRawPath());
            if("open.spotify.com".equals(u.getHost())&&m.matches())return "https://open.spotify.com/embed/playlist/"+m.group(1);
            m=APPLE.matcher(u.getRawPath());
            if("music.apple.com".equals(u.getHost())&&m.matches())
                return "https://music.apple.com/"+m.group(1)+"/playlist/"+m.group(2);
        }catch(RuntimeException ignored){}
        return "";
    }
    static String read(String url)throws Exception{
        String canonical=page(url);
        if(canonical.isEmpty())throw new IOException();
        // Apple sometimes redirects to the localized slug. Validate every destination.
        for(int i=0;i<4;i++){
            HttpURLConnection c=Catalog.open(url);
            c.setInstanceFollowRedirects(false);
            try{
                int code=c.getResponseCode();
                if(code>=300&&code<400){
                    String next=new URL(c.getURL(),c.getHeaderField("Location")).toString();
                    if(!canonical.equals(page(next)))throw new IOException();
                    url=next;continue;
                }
                if(code!=200)throw new IOException();
                return Catalog.text(c.getInputStream(),8_000_000);
            }finally{c.disconnect();}
        }
        throw new IOException();
    }
    final List<String[]> entries=new ArrayList<>();
    String name="";
    int total;
    boolean limited;
    static JSONObject object(JSONObject root,String...keys){
        for(String key:keys){if(root==null)break;root=root.optJSONObject(key);}
        return root==null?new JSONObject():root;
    }
    private static String raw(Document doc,String id){
        Element s=doc.getElementById(id);
        return s==null?"{}":s.data();
    }
    static PublicPlaylist parse(String html,boolean spotify)throws Exception{
        Document doc=Jsoup.parse(html);
        PublicPlaylist p=new PublicPlaylist();
        if(spotify){
            JSONObject entity=object(new JSONObject(raw(doc,"__NEXT_DATA__")),"props","pageProps","state","data","entity");
            p.name=entity.optString("title","");
            if(p.name.isEmpty())p.name=entity.optString("name","");
            JSONArray tracks=entity.optJSONArray("trackList");
            if(tracks==null)throw new IOException("No hay canciones públicas");
            p.total=Math.max(tracks.length(),entity.optInt("totalTracks"));
            p.limited=tracks.length()>=100;
            for(int i=0;i<tracks.length();i++){
                JSONObject t=tracks.optJSONObject(i);
                if(t!=null&&t.optString("uri").startsWith("spotify:track:"))p.add(t.optString("title",""),t.optString("subtitle",""));
            }
        }else{
            JSONObject schema=new JSONObject(raw(doc,"schema:music-playlist"));
            p.name=schema.optString("name","");
            p.total=schema.optInt("numTracks");
            JSONArray pages=new JSONObject(raw(doc,"serialized-server-data")).optJSONArray("data");
            if(pages!=null)for(int k=0;k<pages.length()&&p.entries.isEmpty();k++){
                JSONArray sections=object(pages.optJSONObject(k),"data").optJSONArray("sections");
                if(sections==null)continue;
                for(int j=0;j<sections.length()&&p.entries.isEmpty();j++){
                    JSONArray items=object(sections.optJSONObject(j)).optJSONArray("items");
                    if(items==null)continue;
                    for(int i=0;i<items.length();i++){
                        JSONObject t=items.optJSONObject(i);
                        if(t!=null&&t.has("duration")&&t.has("artistName"))
                            p.add(t.optString("title",""),t.optString("artistName",""));
                    }
                }
            }
            if(p.entries.isEmpty()){
                JSONArray tracks=schema.optJSONArray("track");
                if(tracks!=null)for(int i=0;i<tracks.length();i++){
                    JSONObject t=object(tracks.optJSONObject(i));
                    p.add(t.optString("name",""),object(t,"byArtist").optString("name",""));
                }
            }
        }
        if(p.name.isEmpty()){
            Element meta=doc.selectFirst("meta[property=og:title]");
            if(meta!=null)p.name=meta.attr("content");
        }
        if(p.name.isEmpty())p.name="Mi playlist";
        p.total=Math.max(p.total,p.entries.size());
        if(p.entries.isEmpty())throw new IOException("No hay canciones públicas");
        return p;
    }
    private void add(String song,String artist){
        song=song.trim();artist=artist.replace('\u00a0',' ').trim();
        if(song.isEmpty()||artist.isEmpty()||song.length()>180||artist.length()>220||entries.size()>=500)return;
        entries.add(new String[]{song,artist});
    }
    static JSONObject resolve(String title,String artist)throws Exception{
        String q=title+" "+artist.split(",| & ",2)[0];
        try{
            JSONObject song=choose(title,artist,Catalog.search(q,"yt","song"));
            if(song!=null)return song;
        }catch(Exception ignored){}
        if(Thread.currentThread().isInterrupted())return null;
        return choose(title,artist,MusicFeed.songsFor(q));
    }
    static JSONObject choose(String title,String credit,JSONArray tracks){
        String primary=credit.split("\\s*(?:,| & | feat\\. | x )\\s*",2)[0];
        String artist=HibiWords.clean(primary);
        String want=HibiWords.clean(Titles.compact(title,primary));
        if(want.isEmpty()||artist.isEmpty())return null;
        JSONObject found=null;int best=0;
        for(int i=0;i<tracks.length();i++){
            JSONObject t=tracks.optJSONObject(i);
            if(t==null||!"song".equals(t.optString("kind"))||!Catalog.supported(t.optString("id")))continue;
            String by=t.optString("artist"),got=HibiWords.clean(Titles.compact(t.optString("title"),by));
            if(!HibiWords.artistIs(primary,by)&&!(" "+HibiWords.clean(by)+" ").contains(" "+artist+" "))continue;
            if(got.startsWith(artist+" "))got=got.substring(artist.length()+1);
            int score=got.equals(want)?3:got.startsWith(want+" feat " )||got.startsWith(want+" ft ")?2:0;
            if(score>best){found=t;best=score;}
        }
        return found;
    }
}
