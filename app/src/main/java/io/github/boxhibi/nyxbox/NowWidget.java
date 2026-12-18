package io.github.boxhibi.nyxbox;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
import androidx.media3.common.Player;

public final class NowWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c,AppWidgetManager mgr,int[] ids){refresh(c,null);}
    static void refresh(Context c,Player player){
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        int[] ids=m.getAppWidgetIds(new ComponentName(c,NowWidget.class));
        if(ids.length==0)return;
        RemoteViews view=new RemoteViews(c.getPackageName(),R.layout.widget);
        var prefs=c.getSharedPreferences("widget",0);
        if(player!=null){
            var meta=player.getMediaMetadata();
            prefs.edit().putString("title",String.valueOf(meta.title==null?"NyxBox":meta.title))
                .putString("artist",String.valueOf(meta.artist==null?"Mi música":meta.artist)).apply();
        }
        view.setTextViewText(R.id.title,prefs.getString("title","NyxBox"));
        view.setTextViewText(R.id.artist,prefs.getString("artist","Abre tu biblioteca"));
        view.setImageViewResource(R.id.toggle,player!=null && player.isPlaying()?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play);
        view.setOnClickPendingIntent(R.id.info,PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE));
        int[] controls={R.id.prev,R.id.toggle,R.id.next};
        String[] keys={"prev","toggle","next"};
        for(int i=0;i<3;i++){
            Intent cmd=new Intent(c,Deck.class).setAction("nyx.control").putExtra("cmd",keys[i]);
            view.setOnClickPendingIntent(controls[i],PendingIntent.getService(c,101+i,cmd,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        }
        m.updateAppWidget(ids,view);
    }
}
