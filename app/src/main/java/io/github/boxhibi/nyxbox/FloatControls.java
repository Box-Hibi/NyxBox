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
    TextView label;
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
        bar=null;toggle=null;label=null;
    }
    void fit(){
        var screen=d.getResources().getDisplayMetrics();
        params.x=Math.max(0,Math.min(screen.widthPixels-bar.getChildCount()*dp(45),params.x));
        params.y=Math.max(0,Math.min(screen.heightPixels-dp(100),params.y));
        try{wm.updateViewLayout(bar,params);}catch(RuntimeException e){close();}
    }
    ImageButton button(int icon,String name,String cmd){
        var b=new ImageButton(d);
        b.setImageResource(icon);b.setColorFilter(0xffffffff);b.setBackgroundColor(0);
        b.setContentDescription(name);b.setPadding(dp(10),dp(10),dp(10),dp(10));
        b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        bar.addView(b,dp(45),dp(48));
        b.setOnClickListener(v->{
            if(cmd.equals("close")){enable(false);return;}
            if(cmd.equals("show")){
                if(bar.getChildCount()>1){bar.removeViews(1,bar.getChildCount()-1);toggle=null;label=null;}
                else{
                    levelButton("−","Bajar volumen de NyxBox",-5);
                    label=levelButton("","Cambiar modo juego",0);
                    levelButton("+","Subir volumen de NyxBox",5);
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
    private TextView levelButton(String text,String hint,int delta){
        TextView b=new TextView(d);
        b.setText(text);b.setContentDescription(hint);b.setGravity(Gravity.CENTER);
        b.setTextSize(delta==0?13:22);b.setTextColor(0xffffffff);
        b.setOnClickListener(v->{
            if(delta!=0)d.mix.adjust(delta);
            else try{d.mix.update(new JSONObject().put("game",!d.mix.state().getBoolean("game")));}catch(Exception ignored){}
        });
        bar.addView(b,dp(45),dp(48));return b;
    }
    void refresh(){
        if(!outside||d.current().isEmpty()||!enabled()){close();return;}
        if(bar!=null){
            if(label!=null){label.setText(d.mix.level()+"%");label.setContentDescription("NyxBox "+d.mix.level()+" %, cambiar modo juego");}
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
