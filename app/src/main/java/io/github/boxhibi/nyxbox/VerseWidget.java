package io.github.boxhibi.nyxbox;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.PowerManager;
import android.widget.RemoteViews;
import android.text.*;
import android.text.style.ForegroundColorSpan;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import org.json.JSONObject;

public final class VerseWidget extends AppWidgetProvider {
    static Sync live;
    @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
        if(live!=null)live.refresh();else manager.updateAppWidget(ids,base(c));
    }
    @Override public void onDisabled(Context c){if(live!=null)live.refresh();}
    static RemoteViews base(Context c){
        RemoteViews view=new RemoteViews(c.getPackageName(),R.layout.verse);
        view.setOnClickPendingIntent(R.id.info,PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE));
        int[] controls={R.id.prev,R.id.toggle,R.id.next,R.id.wordMode};
        String[] keys={"prev","toggle","next","verseMode"};
        for(int i=0;i<4;i++){
            Intent cmd=new Intent(c,Deck.class).setAction("nyx.control").putExtra("key",Deck.widgetKey(c)).putExtra("cmd",keys[i]);
            view.setOnClickPendingIntent(controls[i],PendingIntent.getService(c,201+i,cmd,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        }
        view.setTextViewText(R.id.title,"NyxBox");
        return view;
    }
    static final class Sync implements Runnable {
        final Deck d;
        final ExecutorService pool=Executors.newSingleThreadExecutor();
        final TreeMap<Long,String> lines=new TreeMap<>();
        Future<?> lookup;
        String id="",fallback="";
        int[] ids;
        long offset;
        int generation;
        boolean words;
        Sync(Deck deck){d=deck;}
        void stop(){live=null;generation++;d.main.removeCallbacks(this);pool.shutdownNow();}
        void mode(){words=!words;d.prefs.edit().putBoolean("words",words).apply();refresh();}
        void refresh(){
            live=this;d.main.removeCallbacks(this);
            ids=AppWidgetManager.getInstance(d).getAppWidgetIds(new ComponentName(d,VerseWidget.class));
            if(ids.length==0){if(lookup!=null)lookup.cancel(true);id="";generation++;return;}
            words=d.prefs.getBoolean("words",true);
            if(!id.equals(d.current())){
                id=d.current();int ticket=++generation;offset=0;lines.clear();fallback="Buscando letra…";
                if(lookup!=null)lookup.cancel(true);
                if(!id.isEmpty())try{
                    JSONObject song=d.at(d.player.getCurrentMediaItemIndex());
                    lookup=pool.submit(()->{
                        String result="";
                        try{result=MusicFeed.words(song);}catch(Exception ignored){}
                        String text=result;
                        d.main.post(()->{if(ticket==generation){parse(text);refresh();}});
                    });
                }catch(Exception ignored){}
            }
            var v=base(d);
            if(!id.isEmpty()){
                var meta=d.player.getMediaMetadata();
                v.setTextViewText(R.id.title,meta.title);v.setTextViewText(R.id.artist,meta.artist);
                if(NowWidget.art!=null)v.setImageViewBitmap(R.id.cover,NowWidget.art);
            }
            v.setTextViewText(R.id.wordMode,words?"Palabra":"Línea");
            v.setImageViewResource(R.id.toggle,d.player.getPlayWhenReady()?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play);
            AppWidgetManager.getInstance(d).updateAppWidget(ids,v);run();
        }
        void accept(JSONObject msg){
            if(!d.current().equals(msg.optString("id"))||ids==null||ids.length==0)return;
            id=d.current();generation++;offset=msg.optLong("offset");
            if(lookup!=null)lookup.cancel(true);
            parse(msg.optString("text"));refresh();
        }
        void parse(String text){
            lines.clear();fallback="Sin letra sincronizada";
            if(text==null)return;
            Pattern stamp=Pattern.compile("\\[(\\d+):(\\d+)(?:[.:](\\d+))?\\]");
            for(String row:text.split("\n")){
                Matcher m=stamp.matcher(row);
                String clean=m.replaceAll("").replaceAll("<\\d+:\\d+(?:[.:]\\d+)?>","").trim();
                m.reset();
                while(!clean.isEmpty()&&m.find())try{
                    long ms=Long.parseLong(m.group(1))*60000+Long.parseLong(m.group(2))*1000+
                        Integer.parseInt(((m.group(3)==null?"":m.group(3))+"000").substring(0,3));
                    lines.put(ms,clean);
                }catch(NumberFormatException ignored){}
            }
            if(lines.isEmpty()&&!text.trim().isEmpty())fallback=text.trim().split("\n")[0];
        }
        static String time(long ms){return String.format(Locale.ROOT,"%d:%02d",ms/60000,ms/1000%60);}
        public void run(){
            if(ids==null||ids.length==0)return;
            if(d.player.isPlaying())d.main.postDelayed(this,words?650:1000);
            if(!d.getSystemService(PowerManager.class).isInteractive()&&d.player.isPlaying())return;
            long ms=d.player.getCurrentPosition(),dur=Math.max(0,d.player.getDuration()),now=ms+offset;
            var active=lines.floorEntry(now);
            var before=active==null?null:lines.lowerEntry(active.getKey());
            var after=lines.higherEntry(now);
            CharSequence line=active==null?(id.isEmpty()?"Elige una canción":lines.isEmpty()?fallback:"···"):active.getValue();
            if(words&&active!=null){
                var colored=new SpannableString(line);
                long end=after==null?active.getKey()+5000:after.getKey();
                int pos=(int)Math.min(line.length(),line.length()*(now-active.getKey())/Math.max(1,end-active.getKey()));
                while(pos<line.length()&&line.charAt(pos)!=' ')pos++;
                if(pos>0)colored.setSpan(new ForegroundColorSpan(0xffddbbff),0,pos,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                line=colored;
            }
            var v=new RemoteViews(d.getPackageName(),R.layout.verse);
            v.setTextViewText(R.id.above,before==null?"":before.getValue());v.setTextViewText(R.id.verse,line);
            v.setTextViewText(R.id.below,after==null?"":after.getValue());
            v.setTextViewText(R.id.elapsed,time(ms));v.setTextViewText(R.id.length,time(dur));
            v.setProgressBar(R.id.playtime,1000,(int)(1000*ms/Math.max(1,dur)),false);
            AppWidgetManager.getInstance(d).partiallyUpdateAppWidget(ids,v);
        }
    }
}
