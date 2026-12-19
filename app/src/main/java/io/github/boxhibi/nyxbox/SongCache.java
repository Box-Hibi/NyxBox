package io.github.boxhibi.nyxbox;

import android.content.SharedPreferences;
import androidx.media3.common.C;
import androidx.media3.datasource.cache.*;
import java.util.*;
import org.json.*;

/** Keep the actual play history and queued recordings, not a count of cache fragments. */
final class SongCache {
    static final long MB=1024L*1024;
    static final class Limit implements CacheEvictor {
        private final TreeSet<CacheSpan> spans=new TreeSet<>((a,b)->{
            int c=Long.compare(a.lastTouchTimestamp,b.lastTouchTimestamp);
            return c==0?a.compareTo(b):c;
        });
        private long used;
        volatile long max=512*MB;
        @Override public boolean requiresCacheSpanTouches(){return true;}
        @Override public void onCacheInitialized(){}
        @Override public void onStartFile(Cache c,String key,long position,long length){
            if(length!=C.LENGTH_UNSET)trim(c,Math.min(length,5*MB));
        }
        @Override public void onSpanRemoved(Cache c,CacheSpan s){if(spans.remove(s))used-=s.length;}
        @Override public void onSpanAdded(Cache c,CacheSpan s){if(spans.add(s))used+=s.length;trim(c,0);}
        @Override public void onSpanTouched(Cache c,CacheSpan old,CacheSpan fresh){onSpanRemoved(c,old);onSpanAdded(c,fresh);}
        void trim(Cache c,long pending){
            while(used+pending>max&&!spans.isEmpty()){
                CacheSpan first=spans.first();
                c.removeSpan(first);
                if(spans.remove(first))used-=first.length;
            }
        }
    }
    private final SimpleCache cache;
    private final Limit budget;
    private final SharedPreferences index;
    private final ArrayDeque<String> history=new ArrayDeque<>();
    private final Map<String,String> keys=new HashMap<>();
    private volatile Set<String> keep=Collections.emptySet();
    private String playing="";
    volatile int past;
    SongCache(Deck deck,SimpleCache disk,Limit budget){
        cache=disk;this.budget=budget;
        index=deck.getSharedPreferences("window",0);
        past=index.getInt("past",5);
        budget.max=(long)index.getInt("size",512)*MB;
        try{
            JSONObject saved=new JSONObject(index.getString("keys","{}"));
            for(Iterator<String> i=saved.keys();i.hasNext();){String id=i.next();keys.put(id,saved.getString(id));}
            JSONArray before=new JSONArray(index.getString("previous","[]"));
            for(int i=0;i<before.length();i++)history.add(before.getString(i));
            playing=index.getString("current","");
        }catch(Exception ignored){}
    }
    void configure(int previous,int size){
        past=Math.max(0,Math.min(25,previous));
        int cap=Math.max(64,Math.min(5120,size));
        budget.max=cap*MB;
        index.edit().putInt("past",past).putInt("size",cap).apply();
    }
    synchronized void window(String current,List<String> upcoming){
        if(!playing.equals(current)&&!playing.isEmpty()){
            history.remove(playing);history.addFirst(playing);
        }
        playing=current;history.remove(current);
        while(history.size()>past)history.removeLast();
        Set<String> next=new HashSet<>(history);next.add(current);next.addAll(upcoming);
        keep=next;
        index.edit().putString("previous",new JSONArray(history).toString()).putString("current",playing).apply();
    }
    synchronized void remember(String id,String key){
        if(key.equals(keys.put(id,key)))return;
        index.edit().putString("keys",new JSONObject(keys).toString()).apply();
    }
    synchronized Catalog.Source complete(String id){
        String key=keys.get(id);
        if(key==null)return null;
        long len=ContentMetadata.getContentLength(cache.getContentMetadata(key));
        // A partial recording still needs the provider. Do not keep an expired stream URL.
        if(len<=0||!cache.isCached(key,0,len))return null;
        return new Catalog.Source("https://nextbox.invalid/cached","cache",0,key);
    }
    void trim(boolean clear){
        Set<String> unused=new HashSet<>(cache.getKeys());
        synchronized(this){
            if(clear){keys.clear();history.clear();index.edit().remove("previous").apply();}
            else keys.keySet().retainAll(keep);
            unused.removeAll(keys.values());
            index.edit().putString("keys",new JSONObject(keys).toString()).apply();
        }
        for(String key:unused){
            synchronized(this){if(keys.containsValue(key))continue;}
            cache.removeResource(key);
        }
        synchronized(cache){budget.trim(cache,0);}
    }
    long used(){return cache.getCacheSpace();}
    int limit(){return (int)(budget.max/MB);}
}
