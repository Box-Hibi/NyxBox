package io.github.boxhibi.nyxbox;

import org.json.*;
import java.util.*;
import java.util.concurrent.*;

/** Keep the input order even when provider searches finish out of order. */
final class PlaylistImport {
    final MainActivity host;
    PlaylistImport(MainActivity host){this.host=host;}
    volatile int serial;
    private Future<?> task;
    void cancel(){serial++;if(task!=null)task.cancel(true);task=null;}
    private void post(int job,String name,JSONObject json){
        host.main.post(()->{if(serial==job)host.event(name,json);});
    }
    void start(JSONObject args,String url){
        cancel();
        int job=serial,token=args.optInt("token");
        task=host.io.submit(()->{
            ExecutorService pool=Executors.newFixedThreadPool(2);
            try{
                boolean spotify=url.startsWith("https://open.spotify.com/");
                PublicPlaylist list=PublicPlaylist.parse(PublicPlaylist.read(url),spotify);
                List<Future<JSONObject>> active=new ArrayList<>();
                Map<String,Future<JSONObject>> cache=new HashMap<>();
                int count=list.entries.size();
                for(String[] pair:list.entries){
                    String title=pair[0],artist=pair[1],key=title+"\n"+artist;
                    active.add(cache.computeIfAbsent(key,s->pool.submit(()->{
                        if(serial!=job||Thread.currentThread().isInterrupted())return null;
                        try{
                            String q=title+" "+artist.split(",| & ",2)[0];
                            return PublicPlaylist.choose(title,artist,Catalog.search(q,"yt","song"));
                        }catch(Exception|LinkageError ignore){return null;}
                    })));
                }
                int hit=0;
                post(job,"importProgress",new JSONObject().put("token",token).put("name",list.name)
                    .put("total",count).put("available",list.total).put("limited",list.limited));
                for(int i=0;i<count&&job==serial;i++){
                    JSONObject song=null;
                    try{song=active.get(i).get(20,TimeUnit.SECONDS);}
                    catch(TimeoutException slow){active.get(i).cancel(true);}
                    catch(ExecutionException|CancellationException failed){}
                    if(song!=null)hit++;
                    post(job,"importProgress",new JSONObject().put("token",token).put("checked",i+1)
                        .put("hit",hit).put("song",song).put("done",i+1==count));
                }
            }catch(Exception|LinkageError failed){
                post(job,"importUrl",args);
            }finally{pool.shutdownNow();}
        });
    }
}
