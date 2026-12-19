package io.github.boxhibi.nyxbox;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
import androidx.media3.common.Player;

public final class NowWidget extends AppWidgetProvider {
    static android.graphics.Bitmap art;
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
        if(art==null&&prefs.contains("image"))art=android.graphics.BitmapFactory.decodeFile(prefs.getString("image",""));
        if(art!=null)view.setImageViewBitmap(R.id.cover,art);
        else view.setImageViewResource(R.id.cover,R.drawable.nyx);
        int color=android.graphics.Color.parseColor(prefs.getString("tint","#c8adff"));
        view.setTextColor(R.id.artist,color);
        var background=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
            new int[]{0xff141419|((color&0xfcfcfc)>>2),0xff131218});
        var bmp=android.graphics.Bitmap.createBitmap(480,120,android.graphics.Bitmap.Config.ARGB_8888);
        background.setCornerRadius(28);background.setBounds(0,0,480,120);
        background.draw(new android.graphics.Canvas(bmp));view.setImageViewBitmap(R.id.widgetBg,bmp);
        view.setTextViewText(R.id.title,prefs.getString("title","NyxBox"));
        view.setTextViewText(R.id.artist,prefs.getString("artist","Abre tu biblioteca"));
        view.setImageViewResource(R.id.toggle,player!=null && player.isPlaying()?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play);
        view.setOnClickPendingIntent(R.id.info,PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE));
        int[] controls={R.id.prev,R.id.toggle,R.id.next};
        String[] keys={"prev","toggle","next"};
        for(int i=0;i<3;i++){
            Intent cmd=new Intent(c,Deck.class).setAction("nyx.control").putExtra("key",Deck.widgetKey(c)).putExtra("cmd",keys[i]);
            view.setOnClickPendingIntent(controls[i],PendingIntent.getService(c,101+i,cmd,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        }
        m.updateAppWidget(ids,view);
    }
}
