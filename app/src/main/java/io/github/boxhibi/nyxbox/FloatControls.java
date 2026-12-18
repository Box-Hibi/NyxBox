package io.github.boxhibi.nyxbox;

import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.provider.Settings;
import org.json.JSONObject;

/** Opt-in overlay. Only its own buttons receive touches. */
final class FloatControls {
    final Deck d;
    LinearLayout bar;
    ImageButton toggle;
    WindowManager.LayoutParams params;
    WindowManager wm;
    boolean outside;
    FloatControls(Deck service){d=service;}
    int dp(int x){return Math.round(d.getResources().getDisplayMetrics().density*x);}
    boolean enabled(){return d.getSharedPreferences("float",0).getBoolean("on",false)&&Settings.canDrawOverlays(d);}
    void enable(boolean on){
        d.getSharedPreferences("float",0).edit().putBoolean("on",on).apply();
        refresh(); d.notifyUi(on?"Control flotante activado":"Control flotante desactivado");
    }
    void background(boolean b){outside=b;refresh();}
    void close(){
        if(bar!=null)try{wm.removeViewImmediate(bar);}catch(RuntimeException ignored){}
        bar=null;toggle=null;
    }
    void fit(){
        var screen=d.getResources().getDisplayMetrics();
        params.x=Math.max(0,Math.min(screen.widthPixels-bar.getChildCount()*dp(46),params.x));
        params.y=Math.max(0,Math.min(screen.heightPixels-dp(100),params.y));
        try{wm.updateViewLayout(bar,params);}catch(RuntimeException e){close();}
    }
    ImageButton button(int icon,String name,String cmd){
        var b=new ImageButton(d);
        b.setImageResource(icon);b.setColorFilter(0xffffffff);b.setBackgroundColor(0);
        b.setContentDescription(name);b.setPadding(dp(10),dp(10),dp(10),dp(10));
        b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        bar.addView(b,dp(46),dp(48));
        b.setOnClickListener(v->{
            if(cmd.equals("close")){enable(false);return;}
            if(cmd.equals("show")){
                if(bar.getChildCount()>1){bar.removeViews(1,bar.getChildCount()-1);toggle=null;}
                else{
                    button(android.R.drawable.ic_media_previous,"Anterior","prev");
                    toggle=button(android.R.drawable.ic_media_play,"Reproducir o pausar","toggle");
                    button(android.R.drawable.ic_media_next,"Siguiente","next");
                    button(android.R.drawable.ic_menu_close_clear_cancel,"Desactivar","close");
                    refresh();
                }
                if(bar!=null)fit();return;
            }
            try{d.command(cmd,new JSONObject());}catch(Exception ignored){}
        });return b;
    }
    void refresh(){
        if(!outside||d.current().isEmpty()||!enabled()){close();return;}
        if(bar!=null){
            if(toggle!=null)toggle.setImageResource(d.player.getPlayWhenReady()?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play);
            return;
        }
        wm=d.getSystemService(WindowManager.class);
        params=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.START;
        var prefs=d.getSharedPreferences("float",0);
        params.x=prefs.getInt("x",dp(14));params.y=prefs.getInt("y",dp(170));
        bar=new LinearLayout(d);
        var bg=new GradientDrawable();bg.setCornerRadius(dp(25));bg.setColor(0xf0201e29);bg.setStroke(dp(1),0x448d80a9);bar.setBackground(bg);
        var cat=button(R.drawable.cat_notice,"Mostrar u ocultar controles","show");
        cat.setOnTouchListener(new View.OnTouchListener(){
            float x,y;int px,py;boolean dragged;
            public boolean onTouch(View view,MotionEvent e){
                if(bar==null)return true;
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN -> {x=e.getRawX();y=e.getRawY();px=params.x;py=params.y;dragged=false;}
                    case MotionEvent.ACTION_MOVE -> {
                        int dx=(int)(e.getRawX()-x),dy=(int)(e.getRawY()-y);
                        if(dragged||Math.abs(dx)+Math.abs(dy)>dp(6)){dragged=true;params.x=px+dx;params.y=py+dy;fit();}
                    }
                    case MotionEvent.ACTION_UP -> {
                        if(!dragged)view.performClick();
                        else prefs.edit().putInt("x",params.x).putInt("y",params.y).apply();
                    }
                }return true;
            }
        });
        try{wm.addView(bar,params);fit();}catch(RuntimeException e){close();}
    }
}
