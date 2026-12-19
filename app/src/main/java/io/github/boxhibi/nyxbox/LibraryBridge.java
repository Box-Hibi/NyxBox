package io.github.boxhibi.nyxbox;

import android.os.Process;
import androidx.media3.common.*;
import androidx.media3.session.*;
import androidx.media3.session.MediaSession.ControllerInfo;
import androidx.media3.session.MediaLibraryService.MediaLibrarySession;
import androidx.media3.session.MediaLibraryService.LibraryParams;
import com.google.common.collect.ImmutableList;
import com.google.common.util.concurrent.*;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;

/** Browser requests run off the player thread. Never use caller-supplied stream URLs. */
final class LibraryBridge implements MediaLibrarySession.Callback {
    final Deck deck;
    final ListeningExecutorService workers=MoreExecutors.listeningDecorator(Executors.newFixedThreadPool(2));
    final android.util.LruCache<String,JSONObject> resolved=new android.util.LruCache<>(300);
    final android.util.LruCache<String,JSONArray> searches=new android.util.LruCache<>(8);
    static final String ROOT="nyx:root",LOCAL="nyx:local",OFFLINE="nyx:saved",FAV="nyx:favorites";
    LibraryBridge(Deck deck){this.deck=deck;}
    void close(){workers.shutdownNow();}
    private boolean allowed(ControllerInfo c){return c.getUid()==Process.myUid()||c.isTrusted();}
    @Override public MediaSession.ConnectionResult onConnect(MediaSession s,ControllerInfo c){
        if(c.getUid()==Process.myUid())return MediaLibrarySession.Callback.super.onConnect(s,c);
        var commands=MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
            .remove(Player.COMMAND_SET_VIDEO_SURFACE).remove(Player.COMMAND_SET_DEVICE_VOLUME)
            .remove(Player.COMMAND_ADJUST_DEVICE_VOLUME).remove(Player.COMMAND_SET_VOLUME);
        if(!allowed(c))commands.remove(Player.COMMAND_SET_MEDIA_ITEM).remove(Player.COMMAND_CHANGE_MEDIA_ITEMS);
        return new MediaSession.ConnectionResult.AcceptedResultBuilder(s)
            .setAvailablePlayerCommands(commands.build()).build();
    }
    private MediaItem folder(String id,String name){
        return new MediaItem.Builder().setMediaId(id).setMediaMetadata(new MediaMetadata.Builder()
            .setTitle(name).setIsBrowsable(true).setIsPlayable(false).setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED).build()).build();
    }
    private ImmutableList<MediaItem> folders(){
        return ImmutableList.of(folder(LOCAL,"En el teléfono"),folder(OFFLINE,"Descargas"),folder(FAV,"Favoritos"));
    }
    private static <T> ListenableFuture<LibraryResult<T>> denied(){
        return Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_PERMISSION_DENIED));
    }
    @Override public ListenableFuture<LibraryResult<MediaItem>> onGetLibraryRoot(MediaLibrarySession s,ControllerInfo c,LibraryParams p){
        return allowed(c)?Futures.immediateFuture(LibraryResult.ofItem(folder(ROOT,"NyxBox"),p)):denied();
    }
    private JSONArray favorites(){
        try{return new JSONArray(deck.prefs.getString("voiceLikes","[]"));}catch(Exception e){return new JSONArray();}
    }
    private MediaItem remember(JSONObject song)throws Exception{
        MediaItem item=deck.item(song,false);
        resolved.put(item.mediaId,song);
        return item;
    }
    private JSONObject known(String id){
        JSONArray lib=deck.vault.library();
        for(int i=0;i<lib.length();i++){
            JSONObject item=lib.optJSONObject(i);
            if(item!=null&&id.equals(item.optString("id")))return item;
        }
        JSONObject cached=resolved.get(id);
        return cached!=null&&Catalog.supported(id)?cached:null;
    }
    @Override public ListenableFuture<LibraryResult<MediaItem>> onGetItem(MediaLibrarySession s,ControllerInfo c,String id){
        if(!allowed(c))return denied();
        return workers.submit(()->{
            if(ROOT.equals(id))return LibraryResult.ofItem(folder(ROOT,"NyxBox"),null);
            for(var item:folders())if(item.mediaId.equals(id))return LibraryResult.ofItem(item,null);
            JSONObject found=known(id);
            if(found==null)return LibraryResult.ofError(SessionError.ERROR_BAD_VALUE);
            return LibraryResult.ofItem(remember(found),null);
        });
    }
    private LibraryResult<ImmutableList<MediaItem>> page(List<MediaItem> all,int page,int size,LibraryParams p){
        if(page<0||size<1)return LibraryResult.ofError(SessionError.ERROR_BAD_VALUE);
        int from=(int)Math.min(all.size(),(long)page*size);
        int until=(int)Math.min(all.size(),(long)from+size);
        return LibraryResult.ofItemList(all.subList(from,until),p);
    }
    private List<MediaItem> tracks(JSONArray data,String group)throws Exception{
        List<MediaItem> out=new ArrayList<>();
        for(int i=0;i<data.length();i++){
            JSONObject t=data.optJSONObject(i);if(t==null)continue;
            String id=t.optString("id");
            if(!Catalog.supported(id)&&!id.startsWith("content://"))continue;
            if(LOCAL.equals(group)&&t.optBoolean("downloaded")||OFFLINE.equals(group)&&!t.optBoolean("downloaded"))continue;
            if(FAV.equals(group)&&id.startsWith("content://")&&known(id)==null)continue;
            out.add(remember(t));
        }
        return out;
    }
    @Override public ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> onGetChildren(MediaLibrarySession s,ControllerInfo c,String parent,int index,int size,LibraryParams p){
        if(!allowed(c))return denied();
        return workers.submit(()->{
            if(ROOT.equals(parent))return page(folders(),index,size,p);
            if(!LOCAL.equals(parent)&&!OFFLINE.equals(parent)&&!FAV.equals(parent))return LibraryResult.ofError(SessionError.ERROR_BAD_VALUE);
            return page(tracks(FAV.equals(parent)?favorites():deck.vault.library(),parent),index,size,p);
        });
    }
    JSONArray find(String query)throws Exception{
        String raw=query.trim();
        if(raw.length()>180||HibiWords.negative(raw))return new JSONArray();
        String q=HibiWords.literal(raw);
        if(q.matches("(?:mis |my )?(?:favoritos|favoritas|favorites|favourites|canciones favoritas|favorite songs)"))return favorites();
        if(raw.isEmpty()||q.equals("musica")||q.equals("music"))return deck.vault.library();
        if(q.isEmpty())return new JSONArray();
        String source=deck.prefs.getString("voiceSource","yt");
        boolean artist=HibiWords.artistRequest(raw)||HibiVoice.knownArtist(q);
        JSONArray local=Hibi.choices(q,artist,"",deck.vault.library());
        if(local.length()>0||source.equals("local"))return local;
        JSONArray fav=Hibi.choices(q,artist,"",favorites());
        if(fav.length()>0)return fav;
        try{return Hibi.choices(q,artist,"",Catalog.search(q,source,"song"));}
        catch(Exception|LinkageError e){return new JSONArray();}
    }
    @Override public ListenableFuture<LibraryResult<Void>> onSearch(MediaLibrarySession s,ControllerInfo c,String query,LibraryParams p){
        if(!allowed(c))return denied();
        return workers.submit(()->{
            JSONArray results=find(query);
            searches.put(query,results);
            deck.main.post(()->{if(!workers.isShutdown())s.notifySearchResultChanged(c,query,results.length(),p);});
            return LibraryResult.ofVoid();
        });
    }
    @Override public ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> onGetSearchResult(MediaLibrarySession s,ControllerInfo c,String query,int index,int size,LibraryParams p){
        if(!allowed(c))return denied();
        return workers.submit(()->{
            JSONArray hits=searches.get(query);
            return page(tracks(hits!=null?hits:find(query),""),index,size,p);
        });
    }
    @Override public ListenableFuture<List<MediaItem>> onAddMediaItems(MediaSession s,ControllerInfo c,List<MediaItem> requests){
        if(!allowed(c)||requests.size()>200)return Futures.immediateFailedFuture(new IllegalArgumentException());
        return workers.submit(()->{
            List<MediaItem> out=new ArrayList<>();
            for(MediaItem item:requests){
                String q=item.requestMetadata.searchQuery;
                if(q!=null){
                    JSONArray hits=find(q);
                    out.addAll(tracks(hits,FAV));
                }else{
                    JSONObject track=known(item.mediaId);
                    if(track!=null)out.add(remember(track));
                }
            }
            if(out.isEmpty())throw new IllegalArgumentException("Sin coincidencias");
            return out;
        });
    }
}
