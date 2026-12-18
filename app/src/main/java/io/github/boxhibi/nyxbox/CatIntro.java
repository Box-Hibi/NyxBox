package io.github.boxhibi.nyxbox;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.drawable.AnimatedVectorDrawable;
import android.os.SystemClock;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.ImageView;

/** The native vector can keep drawing on RenderThread while WebView starts. */
final class CatIntro extends ImageView {
    private final AnimatedVectorDrawable trace;
    private long start;
    private boolean leaving;
    CatIntro(Context context){
        super(context);
        setScaleType(ScaleType.CENTER);
        setBackgroundColor(0xff100f19);
        setImageResource(R.drawable.cat_trace);
        trace=(AnimatedVectorDrawable)getDrawable();
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        start=SystemClock.uptimeMillis();
        trace.start();
    }
    void reveal(WebView web,boolean motion){
        boolean animated=motion&&ValueAnimator.areAnimatorsEnabled();
        Runnable remove=()->{
            if(leaving||!isAttachedToWindow())return;
            leaving=true;
            long delay=animated?Math.max(0,start+575-SystemClock.uptimeMillis()):0;
            animate().alpha(0).setStartDelay(delay).setDuration(animated?140:0).withEndAction(()->{
                if(getParent() instanceof ViewGroup g)g.removeView(this);
            }).start();
        };
        web.postVisualStateCallback(1,new WebView.VisualStateCallback(){
            @Override public void onComplete(long id){remove.run();}
        });
        postDelayed(remove,900);
    }
}
