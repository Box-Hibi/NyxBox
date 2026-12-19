package io.github.boxhibi.nyxbox;

import org.json.*;
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper;
import java.io.*;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Read public Music shelves without a login. No curated or synthetic fallback list. */
final class MusicFeed {
    static final String REGION="EC";
    static final int LIMIT=160;
    private static JSONObject request(String endpoint,JSONObject body) throws Exception {
        HttpURLConnection c=Catalog.open("https://music.youtube.com/youtubei/v1/"+endpoint+"?alt=json&prettyPrint=false");
        try{
            String version=YoutubeParsingHelper.getYoutubeMusicClientVersion();
            JSONObject client=new JSONObject().put("clientName","WEB_REMIX").put("clientVersion",version)
                .put("hl","es").put("gl",REGION).put("utcOffsetMinutes",-300);
            body.put("context",new JSONObject().put("client",client));
            c.setRequestMethod("POST");c.setDoOutput(true);
            YoutubeParsingHelper.getYoutubeMusicHeaders().forEach((k,v)->c.setRequestProperty(k,String.join(", ",v)));
            c.setRequestProperty("Content-Type","application/json; charset=UTF-8");
            c.setRequestProperty("Accept-Language","es-EC,es;q=0.9");
            byte[] b=body.toString().getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(b.length);
            try(OutputStream out=c.getOutputStream()){out.write(b);}
            if(c.getResponseCode()!=200)throw new IOException("Catálogo sin respuesta");
            return new JSONObject(Catalog.text(c.getInputStream(),12000000));
        }finally{c.disconnect();}
    }
    static JSONArray load(String area) throws Exception {
        String id=switch(area){
            case "home" -> "FEmusic_home";
            case "charts" -> "FEmusic_charts";
            default -> throw new IOException("Sección desconocida");
        };
        JSONObject payload=new JSONObject().put("browseId",id);
        if(area.equals("charts"))payload.put("formData",new JSONObject().put("selectedValues",new JSONArray().put(REGION)));
        JSONArray rows=shelves(request("browse",payload));
        if(rows.length()==0)throw new IOException("Catálogo vacío");
        return rows;
    }
    static JSONObject profile(JSONObject root,String fallback) throws Exception {
        JSONObject info=new JSONObject().put("name",fallback);
        JSONObject header=root.optJSONObject("header");
        List<JSONObject> headers=find(header,"musicImmersiveHeaderRenderer","musicVisualHeaderRenderer","musicResponsiveHeaderRenderer","musicDetailHeaderRenderer");
        if(!headers.isEmpty()){
            JSONObject h=headers.get(0);
            String name=label(obj(h,"title")),pic=image(h);
            if(!name.isEmpty())info.put("name",name);
            if(!pic.isEmpty())info.put("cover",pic);
            String description=label(obj(h,"description"));
            if(!description.isEmpty())info.put("description",brief(description));
        }
        for(JSONObject v:find(header,"subscriberCountText","longSubscriberCountText","shortSubscriberCountText")){
            String value=label(v);
            if(!value.isEmpty()){info.put("subscriberLabel",value);break;}
        }
        for(JSONObject v:find(root,"musicDescriptionShelfRenderer")){
            String desc=label(obj(v,"description"));
            if(!desc.isEmpty()){info.put("description",brief(desc));break;}
        }
        JSONArray albums=new JSONArray(),tracks=new JSONArray(),groups=shelves(root);
        for(int i=0;i<groups.length();i++){
            JSONArray list=groups.getJSONObject(i).getJSONArray("items");
            for(int k=0;k<list.length();k++){
                JSONObject t=list.getJSONObject(k);
                if("album".equals(t.optString("kind")))albums.put(t);
                if("song".equals(t.optString("kind")))tracks.put(t);
            }
        }
        if(tracks.length()==0&&albums.length()==0)throw new IOException("Perfil sin secciones");
        return new JSONObject().put("profile",info.put("albums",albums)).put("tracks",tracks);
    }
    static String brief(String value){
        String s=value==null?"":value.replaceAll("https?://\\S+","").replaceAll("\\s+"," ").trim();
        if(s.length()<=180)return s;
        int i=s.lastIndexOf(' ',180);
        return s.substring(0,i>120?i:180)+"…";
    }
    static JSONObject artistPage(JSONObject args) throws Exception {
        String id=args.optString("browse"),url=args.optString("id"),name=args.optString("name");
        if(id.isEmpty()&&url.contains("/channel/"))id=url.split("/channel/",2)[1].split("[?/#]")[0];
        if(id.matches("UC[A-Za-z0-9_-]{10,75}")){
            try{
                return profile(request("browse",new JSONObject().put("browseId",id)),name);
            }catch(Exception unavailable){url="https://www.youtube.com/channel/"+id;}
        }
        JSONObject info=Catalog.artistMeta(url);
        return new JSONObject().put("profile",info).put("tracks",Catalog.collection(url,true));
    }
    static JSONArray collection(String id) throws Exception {
        if(!id.matches("(VL|MPRE|UC|OLAK)[a-zA-Z0-9_-]{5,200}"))throw new IOException("Lista no válida");
        JSONArray rows=shelves(request("browse",new JSONObject().put("browseId",id)));
        JSONArray songs=new JSONArray();
        for(int i=0;i<rows.length();i++){
            JSONArray a=rows.getJSONObject(i).getJSONArray("items");
            for(int j=0;j<a.length();j++)if("song".equals(a.getJSONObject(j).optString("kind")))songs.put(a.get(j));
        }
        if(songs.length()==0)throw new IOException("Lista sin canciones");
        return songs;
    }
    static String words(JSONObject t)throws Exception{
        String id=t.optString("id"),title=t.optString("title"),artist=t.optString("artist");
        String found="";
        try{found=Catalog.lyrics(title,artist,t.optLong("duration"));}catch(Exception ignored){}
        if(!found.isEmpty())return found;
        if(!Catalog.supported(id))return "";
        String video=android.net.Uri.parse(id).getQueryParameter("v");
        if(video==null||!video.matches("[a-zA-Z0-9_-]{11}"))return "";
        JSONObject page=request("next",new JSONObject().put("videoId",video).put("isAudioOnly",true));
        for(JSONObject b:find(page,"browseEndpoint")){
            String key=str(b,"browseId");
            if(!key.startsWith("MPLY"))continue;
            JSONObject lyrics=request("browse",new JSONObject().put("browseId",key));
            for(JSONObject block:find(lyrics,"musicDescriptionShelfRenderer")){
                String s=label(obj(block,"description"));
                if(!s.isEmpty())return s;
            }
        }
        return "";
    }
    static JSONArray songsFor(String query)throws Exception{
        JSONObject root=request("search",new JSONObject().put("query",query));
        JSONArray out=new JSONArray();Set<String> ids=new HashSet<>();
        for(JSONObject row:find(root,"musicResponsiveListItemRenderer")){
            JSONObject track=item(row);
            if(track!=null&&"song".equals(track.optString("kind"))&&ids.add(track.getString("id")))out.put(track);
            if(out.length()>=24)break;
        }
        return out;
    }
    static JSONArray radio(String video) throws Exception {
        if(!video.matches("[A-Za-z0-9_-]{11}"))throw new IOException("Pista no válida");
        JSONObject root=request("next",new JSONObject().put("videoId",video).put("playlistId","RDAMVM"+video)
            .put("isAudioOnly",true).put("enablePersistentPlaylistPanel",true));
        JSONArray out=new JSONArray();Set<String> seen=new HashSet<>();
        for(JSONObject panel:find(root,"playlistPanelVideoRenderer")){
            JSONObject track=item(panel);
            if(track!=null&&seen.add(track.getString("id")))out.put(track);
        }
        if(out.length()<2)throw new IOException("Radio vacía");
        return out;
    }
    private static JSONObject obj(JSONObject o,String... names){
        for(String key:names){if(o==null)return null;o=o.optJSONObject(key);}
        return o;
    }
    private static String str(JSONObject o,String name){return o==null?"":o.optString(name,"");}
    private static JSONArray array(JSONObject o,String name){
        JSONArray a=o==null?null:o.optJSONArray(name);return a==null?new JSONArray():a;
    }
    private static String label(JSONObject o){
        String text=str(o,"simpleText");
        if(!text.isEmpty())return text;
        StringBuilder b=new StringBuilder();JSONArray parts=array(o,"runs");
        for(int i=0;i<parts.length();i++)b.append(str(parts.optJSONObject(i),"text"));
        return b.toString().trim();
    }
    private static List<JSONObject> find(JSONObject root,String... names){
        List<JSONObject> result=new ArrayList<>();
        collect(root,new HashSet<>(Arrays.asList(names)),result,0);
        return result;
    }
    private static void collect(Object node,Set<String> keys,List<JSONObject> output,int depth){
        if(depth>36 || output.size()>=LIMIT)return;
        if(node instanceof JSONObject o){
            for(Iterator<String> it=o.keys();it.hasNext();){
                String k=it.next();
                if(k.equals("menu")||k.equals("responseContext")||k.equals("trackingParams"))continue;
                if(keys.contains(k)&&o.optJSONObject(k)!=null)output.add(o.optJSONObject(k));
                else collect(o.opt(k),keys,output,depth+1);
            }
        }else if(node instanceof JSONArray a){
            for(int i=0;i<a.length();i++)collect(a.opt(i),keys,output,depth+1);
        }
    }
    private static String image(JSONObject item){
        JSONObject image=obj(item,"thumbnailRenderer","musicThumbnailRenderer");
        if(image==null)image=obj(item,"thumbnail","musicThumbnailRenderer");
        JSONArray list=array(image==null?obj(item,"thumbnail"):obj(image,"thumbnail"),"thumbnails");
        String best="";int largest=-1;
        for(int i=0;i<list.length();i++){
            JSONObject m=list.optJSONObject(i);String url=str(m,"url");
            if(url.startsWith("//"))url="https:"+url;
            if(url.startsWith("https://")&&m.optInt("width")>=largest){best=url;largest=m.optInt("width");}
        }
        return best;
    }
    private static String artist(JSONObject info){
        JSONArray runs=array(info,"runs");
        for(int i=0;i<runs.length();i++){
            JSONObject run=runs.optJSONObject(i);
            if(str(obj(run,"navigationEndpoint","browseEndpoint"),"browseId").startsWith("UC"))return str(run,"text");
        }
        return label(info).replaceFirst("(?i)^(video|vídeo|canción|álbum|single|sencillo|playlist|song)\\s*[•·]\\s*","").split("[•·]")[0].trim();
    }
    static JSONObject item(JSONObject raw) throws Exception {
        if(raw==null)return null;
        JSONArray columns=array(raw,"flexColumns");
        JSONObject title=columns.length()==0?obj(raw,"title"):obj(columns.optJSONObject(0),"musicResponsiveListItemFlexColumnRenderer","text");
        String name=label(title);
        if(name.isEmpty())return null;
        JSONObject info=columns.length()<2?obj(raw,"subtitle"):obj(columns.optJSONObject(1),"musicResponsiveListItemFlexColumnRenderer","text");
        if(info==null)info=obj(raw,"longBylineText");
        JSONObject run=array(title,"runs").optJSONObject(0);
        JSONObject where=obj(raw,"navigationEndpoint");
        JSONObject watch=obj(where,"watchEndpoint");
        if(watch==null)watch=obj(run,"navigationEndpoint","watchEndpoint");
        String video=str(watch,"videoId");
        if(video.isEmpty())video=str(obj(raw,"playlistItemData"),"videoId");
        if(video.isEmpty())video=str(raw,"videoId");
        JSONObject browse=obj(where,"browseEndpoint");
        if(browse==null)browse=obj(run,"navigationEndpoint","browseEndpoint");
        String b=str(browse,"browseId"),picture=image(raw);
        if(b.isEmpty()&&video.isEmpty()){
            String pl=str(obj(where,"watchPlaylistEndpoint"),"playlistId");
            if(!pl.isEmpty())b="VL"+pl;
        }
        JSONObject result=new JSONObject().put("title",name).put("artist",artist(info)).put("cover",picture).put("source","YouTube");
        for(JSONObject endpoint:find(info,"browseEndpoint")){
            String id=str(endpoint,"browseId");
            if(id.matches("UC[A-Za-z0-9_-]{10,75}")){
                result.put("artistBrowse",id).put("artistUrl","https://www.youtube.com/channel/"+id);break;
            }
        }
        if(video.matches("[A-Za-z0-9_-]{11}")){
            String type=str(obj(watch,"watchEndpointMusicSupportedConfigs","watchEndpointMusicConfig"),"musicVideoType");
            boolean clip=type.contains("OMV")||type.contains("UGC")||raw.optString("aspectRatio").contains("16_9");
            if(picture.isEmpty())result.put("cover","https://i.ytimg.com/vi/"+video+"/hqdefault.jpg");
            String length=label(obj(raw,"lengthText"));
            if(length.isEmpty())length=label(obj(array(raw,"fixedColumns").optJSONObject(0),"musicResponsiveListItemFixedColumnRenderer","text"));
            int seconds=0;
            if(length.matches("\\d{1,3}:\\d{2}(:\\d{2})?"))for(String part:length.split(":"))seconds=seconds*60+Integer.parseInt(part);
            return result.put("id","https://www.youtube.com/watch?v="+video).put("kind","song")
                .put("clip",clip).put("duration",seconds);
        }
        if(!b.matches("(VL|MPRE|UC|OLAK)[A-Za-z0-9_-]{5,200}"))return null;
        String kind=b.startsWith("UC")?"artist":b.startsWith("MPRE")?"album":"list";
        String url=b.startsWith("VL")?"https://music.youtube.com/playlist?list="+b.substring(2):"https://music.youtube.com/browse/"+b;
        return result.put("id",url).put("browse",b).put("kind",kind);
    }
    static JSONArray shelves(JSONObject root) throws Exception {
        JSONArray out=new JSONArray();Set<String> seen=new HashSet<>();
        JSONObject contents=root.optJSONObject("contents");
        for(JSONObject shelf:find(contents,"musicCarouselShelfRenderer","musicShelfRenderer","musicPlaylistShelfRenderer","gridRenderer")){
            JSONObject header=obj(shelf,"header","musicCarouselShelfBasicHeaderRenderer");
            String title=label(obj(header,"title"));
            if(title.isEmpty())title=label(obj(shelf,"title"));
            if(title.isEmpty())title=label(obj(header,"strapline"));
            JSONArray items=new JSONArray(),cards=array(shelf,shelf.has("contents")?"contents":"items");
            for(int j=0;j<cards.length()&&seen.size()<LIMIT;j++){
                JSONObject card=cards.optJSONObject(j);
                if(card==null)continue;
                JSONObject raw=card.optJSONObject("musicTwoRowItemRenderer");
                if(raw==null)raw=card.optJSONObject("musicResponsiveListItemRenderer");
                JSONObject t=item(raw);
                if(t!=null&&seen.add(t.getString("id")))items.put(t);
            }
            if(items.length()>0)out.put(new JSONObject().put("title",title.isEmpty()?"Para escuchar":title).put("items",items));
        }
        return out;
    }
}
