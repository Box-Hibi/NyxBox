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
import java.util.concurrent.*;
import java.util.zip.GZIPInputStream;

/** Extract public metadata and resolve ephemeral streams off the UI thread. */
final class Catalog extends Downloader {
    static final String UA="Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36";
    static { NewPipe.init(new Catalog()); }
    static HttpURLConnection open(String url) throws IOException {
        if(!url.startsWith("https://")) throw new IOException("Se requiere HTTPS");
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(6500); c.setReadTimeout(9500);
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
        for(Image i:images) if(i.getWidth()>best.getWidth() && i.getWidth()<=2200) best=i;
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
            } else if(info instanceof ChannelInfoItem channel){
                o.put("kind","artist").put("subscribers",channel.getSubscriberCount());
            }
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
            case "video" -> "music_videos";
            case "clips" -> "videos";
            default -> "music_songs";
        };
        if(src.equals("sc")) filter=type.equals("artist")?"users":type.equals("song")?"tracks":"playlists";
        if(src.equals("bc")) filter="all";
        try{
            JSONArray a=query(provider,q,filter);
            // NewPipe returns albums as playlist items even in the dedicated music album filter.
            if(provider==ServiceList.YouTube&&type.equals("album")){
                for(int i=0;i<a.length();i++){
                    JSONObject record=a.getJSONObject(i);
                    if("list".equals(record.optString("kind")))record.put("kind","album");
                }
            }
            if(type.equals("video")||type.equals("clips"))for(int i=0;i<a.length();i++)a.getJSONObject(i).put("clip",true);
            if(a.length()>0 || provider!=ServiceList.YouTube || type.equals("video")||type.equals("clips")) return a;
        } catch(Exception e){if(provider!=ServiceList.YouTube || type.equals("video")||type.equals("clips")) throw e;}
        return query(provider,q,type.equals("artist")?"channels":type.equals("song")?"videos":"playlists");
    }
    static JSONArray query(StreamingService p,String q,String filter) throws Exception {
        return items(SearchInfo.getInfo(p,p.getSearchQHFactory().fromQuery(q,Collections.singletonList(filter),"")).getRelatedItems());
    }
    static JSONArray themed(String query)throws Exception{
        JSONArray lists=search(query,"yt","list");
        for(int i=0;i<Math.min(4,lists.length());i++){
            JSONObject result=lists.getJSONObject(i);
            String url=result.optString("id");
            if(!"list".equals(result.optString("kind"))||!supported(url))continue;
            try{
                var info=PlaylistInfo.getInfo(NewPipe.getServiceByUrl(url),url);
                JSONArray tracks=items(info.getRelatedItems());
                if(tracks.length()>0)return tracks;
            }catch(Exception ignored){}
        }
        return new JSONArray();
    }
    static JSONObject artistMeta(String url) throws Exception {
        if(!supported(url))throw new IOException();
        ChannelInfo channel=ChannelInfo.getInfo(NewPipe.getServiceByUrl(url),url);
        String pic=cover(channel.getAvatars());
        if(pic.isEmpty())pic=cover(channel.getBanners());
        return new JSONObject().put("subscribers",channel.getSubscriberCount()).put("cover",pic)
            .put("name",channel.getName()).put("description",MusicFeed.brief(channel.getDescription()));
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
        return imported(url).getJSONArray("tracks");
    }
    static JSONObject imported(String url)throws Exception {
        if(!supported(url))throw new IOException();
        StreamingService p=NewPipe.getServiceByUrl(url);
        PlaylistInfo pl=PlaylistInfo.getInfo(p,url);
        List<StreamInfoItem> all=new ArrayList<>(pl.getRelatedItems());
        Page page=pl.getNextPage();
        for(int i=0; i<9 && Page.isValid(page) && all.size()<500; i++){
            var next=PlaylistInfo.getMoreItems(p,url,page);
            all.addAll(next.getItems()); page=next.getNextPage();
        }
        return new JSONObject().put("name",pl.getName()).put("tracks",items(all)).put("more",Page.isValid(page));
    }
    static final class Source {
        final String url,format,key;
        final int kbps;
        Source(String url,String format,int kbps,String key){
            this.url=url;this.format=format;this.kbps=kbps;this.key=key;
        }
    }
    // Share extraction between playback, prefetch and downloads. Each rendition gets its own cache key.
    static final class Options {
        final long created=System.currentTimeMillis();
        final List<Source> list;
        int index;
        Options(List<Source> list){this.list=list;}
        synchronized Source current(){return list.get(index);}
        synchronized boolean advance(){
            if(index+1>=list.size())return false;
            index++;return true;
        }
    }
    static final Map<String,Options> streams=new ConcurrentHashMap<>();
    static final Map<String,FutureTask<Options>> pending=new ConcurrentHashMap<>();
    static String key(String id,boolean low,boolean video){return id+(video?"|video":low?"|eco":"|audio");}
    static void invalidate(String id){
        streams.remove(key(id,false,false));streams.remove(key(id,true,false));streams.keySet().removeIf(s->s.startsWith(id+"|video"));
    }
    static void recover(String id,boolean low,int attempt){
        String k=key(id,low,false);
        Options options=streams.get(k);
        if(options!=null && (attempt>1 || !options.advance()))streams.remove(k,options);
    }
    static Source resolve(String id,boolean low,boolean video) throws Exception {
        return resolve(id,low,video,false,720);
    }
    static Source resolve(String id,boolean low,boolean video,boolean split,int height) throws Exception {
        if(!supported(id))throw new IOException("Enlace no compatible");
        String k=key(id,low,video)+(video?(split?"|split":"|muxed")+height:"");
        Options cached=streams.get(k);
        long now=System.currentTimeMillis();
        if(cached!=null && now-cached.created<900000)return cached.current();
        FutureTask<Options> fresh=new FutureTask<>(()->{
            Options result=extract(id,low,video,split,height);
            if(streams.size()>=64)streams.clear();
            streams.put(k,result);
            return result;
        });
        FutureTask<Options> existing=pending.putIfAbsent(k,fresh);
        if(existing!=null)return existing.get(12,TimeUnit.SECONDS).current();
        try{fresh.run();return fresh.get().current();}
        finally{pending.remove(k,fresh);}
    }
    private static Options extract(String id,boolean low,boolean video,boolean split,int height) throws Exception {
        var extractor=NewPipe.getServiceByUrl(id).getStreamExtractor(id);
        extractor.fetchPage();
        ArrayList<Source> choices=new ArrayList<>();
        if(video){
            var list=split?extractor.getVideoOnlyStreams():extractor.getVideoStreams();
            for(VideoStream v:list){
                if(!v.isUrl() || v.getDeliveryMethod()!=DeliveryMethod.PROGRESSIVE_HTTP ||
                    v.isVideoOnly()!=split || !v.getContent().startsWith("https://"))continue;
                int h=v.getHeight();
                if(h<=0)try{h=Integer.parseInt(v.getResolution().split("p")[0]);}catch(Exception ignored){}
                String codec=String.valueOf(v.getCodec());
                int score=(h<=height?height-h:10000+h)+(codec.startsWith("avc")?0:50);
                choices.add(new Source(v.getContent(),codec,score,v.getContent()));
            }
            choices.sort(Comparator.comparingInt(s->s.kbps));
        }else{
            Set<String> seen=new HashSet<>();
            for(AudioStream a:extractor.getAudioStreams()){
                if(!a.isUrl() || a.getDeliveryMethod()!=DeliveryMethod.PROGRESSIVE_HTTP || !a.getContent().startsWith("https://"))continue;
                String url=a.getContent();
                if(!seen.add(url))continue;
                int rate=Math.max(a.getAverageBitrate(),a.getBitrate()/1000);
                String format=a.getFormat()==null?"Audio":a.getFormat().getName();
                Uri uri=Uri.parse(url);
                String revision=uri.getQueryParameter("lmt"),length=uri.getQueryParameter("clen");
                // Only reuse bytes across signed URLs when the media revision is unambiguous.
                String cacheKey=revision!=null && length!=null && a.getItag()>0?
                    id+"|"+a.getItag()+"|"+a.getAudioTrackId()+"|"+revision+"|"+length:url;
                choices.add(new Source(url,format,rate,cacheKey));
            }
            choices.sort(Comparator.comparingInt(s->s.kbps<=0?Integer.MAX_VALUE:low?s.kbps:-s.kbps));
        }
        if(choices.isEmpty())throw new IOException("Sin formato compatible");
        return new Options(choices);
    }
    static String lyrics(String title,String artist,long duration) throws Exception {
        String args="track_name="+Uri.encode(title)+"&artist_name="+Uri.encode(artist);
        String plain="";
        for(int k=0;k<2&&!Thread.currentThread().isInterrupted();k++){
            HttpURLConnection c=open("https://lrclib.net/api/"+(k==0?"get?":"search?")+args+(k==0 && duration>0?"&duration="+duration:""));
            c.setConnectTimeout(2200);c.setReadTimeout(2800);
            c.setRequestProperty("User-Agent","NyxBox/1.9.1 (https://github.com/Box-Hibi/NyxBox)");
            try{
                if(c.getResponseCode()!=200) continue;
                String body=text(c.getInputStream(),3000000);
                JSONArray arr=k==0?new JSONArray().put(new JSONObject(body)):new JSONArray(body);
                String best="";long distance=Long.MAX_VALUE;
                for(int i=0;i<arr.length();i++){
                    JSONObject o=arr.getJSONObject(i);
                    if(!LyricSearch.same(title,o.optString("trackName"))||!LyricSearch.same(artist,o.optString("artistName")))continue;
                    long gap=duration>0?Math.abs(duration-o.optLong("duration",-1)):0;
                    if(gap<=4&&gap<distance&&!o.isNull("syncedLyrics")&&!o.optString("syncedLyrics").trim().isEmpty()){
                        best=o.getString("syncedLyrics");distance=gap;
                    }
                    if(plain.isEmpty()&&!o.isNull("plainLyrics"))plain=o.optString("plainLyrics");
                }
                if(!best.isEmpty())return best;
            } finally{c.disconnect();}
        }
        return plain;
    }
}
