package io.github.boxhibi.nyxbox;

import android.net.Uri;
import org.json.*;
import org.schabi.newpipe.extractor.*;
import org.schabi.newpipe.extractor.channel.*;
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo;
import org.schabi.newpipe.extractor.downloader.*;
import org.schabi.newpipe.extractor.playlist.*;
import org.schabi.newpipe.extractor.search.SearchInfo;
import org.schabi.newpipe.extractor.stream.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

/** Extract public metadata and resolve ephemeral streams off the UI thread. */
final class Catalog extends Downloader {
    static final String UA="Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36";
    static { NewPipe.init(new Catalog()); }
    static HttpURLConnection open(String url) throws IOException {
        if(!url.startsWith("https://")) throw new IOException("Se requiere HTTPS");
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(11000); c.setReadTimeout(16000);
        c.setRequestProperty("User-Agent",UA);
        return c;
    }
    static String text(InputStream in,int limit) throws IOException {
        try(in; ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[16384]; int n;
            while((n=in.read(buf))!=-1){
                if(out.size()+n>limit) throw new IOException("Respuesta demasiado grande");
                out.write(buf,0,n);
            }
            return out.toString("UTF-8");
        }
    }
    @Override public Response execute(Request req) throws IOException {
        HttpURLConnection c=open(req.url());
        try{
            c.setRequestMethod(req.httpMethod());
            req.headers().forEach((k,v)->{if(!k.equalsIgnoreCase("Accept-Encoding")) c.setRequestProperty(k,String.join(", ",v));});
            if(req.dataToSend()!=null){
                c.setDoOutput(true);
                try(OutputStream out=c.getOutputStream()){out.write(req.dataToSend());}
            }
            int status=c.getResponseCode();
            InputStream in=status>=400?c.getErrorStream():c.getInputStream();
            if(in!=null && "gzip".equalsIgnoreCase(c.getContentEncoding())) in=new GZIPInputStream(in);
            Map<String,List<String>> headers=new HashMap<>(c.getHeaderFields());
            headers.remove(null);
            return new Response(status,c.getResponseMessage(),headers,in==null?"":text(in,16000000),c.getURL().toString());
        } finally {c.disconnect();}
    }
    static boolean supported(String url) {
        Uri uri=Uri.parse(url); String h=uri.getHost();
        return "https".equals(uri.getScheme()) && h!=null && uri.getUserInfo()==null &&
            h.matches("([a-zA-Z0-9.-]+\\.)?(youtube\\.com|soundcloud\\.com|bandcamp\\.com|youtu\\.be)");
    }
    static String cover(List<Image> images){
        if(images==null || images.isEmpty()) return "";
        Image best=images.get(0);
        for(Image i:images) if(i.getWidth()>best.getWidth() && i.getWidth()<=1000) best=i;
        String url=best.getUrl();
        return url.startsWith("//")?"https:"+url:url;
    }
    static JSONObject song(String id,String name,String artist,long duration,List<Image> images) throws JSONException {
        String host=Uri.parse(id).getHost();
        return new JSONObject().put("id",id).put("kind","song").put("title",name).put("artist",artist)
            .put("cover",cover(images)).put("duration",Math.max(0,duration))
            .put("source",host.contains("soundcloud")?"SoundCloud":host.contains("bandcamp")?"Bandcamp":"YouTube");
    }
    static JSONArray items(List<? extends InfoItem> list) throws Exception {
        JSONArray result=new JSONArray();
        for(InfoItem info:list){
            if(!supported(info.getUrl())) continue;
            JSONObject o=song(info.getUrl(),info.getName(),"Artista",0,info.getThumbnails());
            if(info instanceof StreamInfoItem s){
                o.put("artist",s.getUploaderName()).put("artistUrl",s.getUploaderUrl()).put("duration",Math.max(0,s.getDuration()));
            } else if(info instanceof PlaylistInfoItem p){
                o.put("kind","list").put("artist",p.getUploaderName()).put("count",p.getStreamCount());
            } else if(info instanceof ChannelInfoItem) o.put("kind","artist");
            else continue;
            result.put(o);
        }
        return result;
    }
    static JSONArray search(String q,String src,String type) throws Exception {
        if(supported(q)){
            if(Uri.parse(q).getQueryParameter("list")!=null || q.contains("/sets/") || q.contains("/album/")) return collection(q,false);
            if(q.contains("/channel/") || q.contains("/@")) return collection(q,true);
            StreamInfo s=StreamInfo.getInfo(q);
            return new JSONArray().put(song(q,s.getName(),s.getUploaderName(),s.getDuration(),s.getThumbnails()).put("artistUrl",s.getUploaderUrl()));
        }
        StreamingService provider=src.equals("sc")?ServiceList.SoundCloud:src.equals("bc")?ServiceList.Bandcamp:ServiceList.YouTube;
        String filter=switch(type){
            case "artist" -> "music_artists";
            case "album" -> "music_albums";
            case "list" -> "music_playlists";
            case "video" -> "videos";
            default -> "music_songs";
        };
        if(src.equals("sc")) filter=type.equals("artist")?"users":type.equals("song")?"tracks":"playlists";
        if(src.equals("bc")) filter="all";
        try{
            JSONArray a=query(provider,q,filter);
            if(a.length()>0 || provider!=ServiceList.YouTube || type.equals("video")) return a;
        } catch(Exception e){if(provider!=ServiceList.YouTube || type.equals("video")) throw e;}
        return query(provider,q,type.equals("artist")?"channels":type.equals("song")?"videos":"playlists");
    }
    static JSONArray query(StreamingService p,String q,String filter) throws Exception {
        return items(SearchInfo.getInfo(p,p.getSearchQHFactory().fromQuery(q,Collections.singletonList(filter),"")).getRelatedItems());
    }
    static JSONArray collection(String url,boolean artist) throws Exception {
        if(!supported(url)) throw new IOException();
        StreamingService p=NewPipe.getServiceByUrl(url);
        if(artist){
            ChannelInfo ch=ChannelInfo.getInfo(p,url);
            for(var tab:ch.getTabs()) {
                try {
                    JSONArray a=items(ChannelTabInfo.getInfo(p,tab).getRelatedItems());
                    if(a.length()>0) return a;
                } catch(Exception ignored){}
            }
            return search(ch.getName(),p==ServiceList.SoundCloud?"sc":p==ServiceList.Bandcamp?"bc":"yt","song");
        }
        PlaylistInfo pl=PlaylistInfo.getInfo(p,url);
        List<StreamInfoItem> all=new ArrayList<>(pl.getRelatedItems());
        Page page=pl.getNextPage();
        for(int i=0; i<9 && Page.isValid(page) && all.size()<500; i++){
            var next=PlaylistInfo.getMoreItems(p,url,page);
            all.addAll(next.getItems()); page=next.getNextPage();
        }
        return items(all);
    }
    static final class Source {
        final String url,format; final int kbps; final long created=System.currentTimeMillis();
        Source(String u,String f,int rate){url=u;format=f;kbps=rate;}
    }
    static final Map<String,Source> streams=new ConcurrentHashMap<>();
    static void invalidate(String id){streams.remove(id+"false");streams.remove(id+"true");streams.remove(id+"video");}
    static Source resolve(String id,boolean low,boolean video) throws Exception {
        if(!supported(id)) throw new IOException();
        String key=id+(video?"video":String.valueOf(low));
        Source cached=streams.get(key);
        if(cached!=null && System.currentTimeMillis()-cached.created<900000) return cached;
        StreamInfo info=StreamInfo.getInfo(id);
        Source best=null;
        if(video){
            for(VideoStream v:info.getVideoStreams()){
                if(v.isUrl() && v.getDeliveryMethod()==DeliveryMethod.PROGRESSIVE_HTTP && !v.isVideoOnly() && v.getContent().startsWith("https://")){
                    best=new Source(v.getContent(),"Vídeo",0); break;
                }
            }
        } else {
            for(AudioStream a:info.getAudioStreams()){
                if(!a.isUrl() || a.getDeliveryMethod()!=DeliveryMethod.PROGRESSIVE_HTTP || !a.getContent().startsWith("https://")) continue;
                int rate=Math.max(a.getAverageBitrate(),a.getBitrate()/1000);
                if(best==null || (low?rate>0 && rate<best.kbps:rate>best.kbps))
                    best=new Source(a.getContent(),a.getFormat()==null?"Audio":a.getFormat().getName(),rate);
            }
        }
        if(best==null) throw new IOException("Sin formato compatible");
        if(streams.size()>64) streams.clear();
        streams.put(key,best);
        return best;
    }
    static String lyrics(String title,String artist,long duration) throws Exception {
        String args="track_name="+Uri.encode(title)+"&artist_name="+Uri.encode(artist);
        for(int k=0;k<2;k++){
            HttpURLConnection c=open("https://lrclib.net/api/"+(k==0?"get?":"search?")+args+(k==0 && duration>0?"&duration="+duration:""));
            c.setRequestProperty("User-Agent","NyxBox/1.0 (https://github.com/Box-Hibi/NyxBox)");
            try{
                if(c.getResponseCode()!=200) continue;
                String body=text(c.getInputStream(),3000000);
                JSONArray arr=k==0?new JSONArray().put(new JSONObject(body)):new JSONArray(body);
                String plain="";
                for(int i=0;i<arr.length();i++){
                    JSONObject o=arr.getJSONObject(i);
                    if(!o.isNull("syncedLyrics") && !o.optString("syncedLyrics").isEmpty()) return o.getString("syncedLyrics");
                    if(plain.isEmpty() && !o.isNull("plainLyrics")) plain=o.optString("plainLyrics");
                }
                if(!plain.isEmpty()) return plain;
            } finally{c.disconnect();}
        }
        return "";
    }
}
