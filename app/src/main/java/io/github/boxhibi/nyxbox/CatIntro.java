package io.github.boxhibi.nyxbox;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.webkit.WebView;

/** Trace the supplied mark during WebView startup, independently of network requests. */
final class CatIntro extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path cat=new Path(),portion=new Path();
    private final PathMeasure contour;
    private long start;
    private boolean painted,leaving;
    CatIntro(Context context){
        super(context);
        setBackgroundColor(0xff100f19);
        cat.moveTo(-31,-8);cat.lineTo(-27,-34);cat.lineTo(-11,-20);
        cat.quadTo(0,-24,11,-20);cat.lineTo(27,-34);cat.lineTo(31,-8);cat.lineTo(33,8);
        cat.quadTo(33,32,0,35);cat.quadTo(-33,32,-33,8);cat.close();
        contour=new PathMeasure(cat,true);
        paint.setStrokeJoin(Paint.Join.ROUND);paint.setStrokeCap(Paint.Cap.ROUND);
    }
    void reveal(WebView web,boolean motion){
        if(!motion)start=-1;
        web.postVisualStateCallback(1,new WebView.VisualStateCallback(){
            @Override public void onComplete(long id){painted=true;invalidate();}
        });
        postDelayed(()->{painted=true;invalidate();},800);
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        long now=SystemClock.uptimeMillis();
        if(start==0)start=now;
        float t=ValueAnimator.areAnimatorsEnabled()&&start>=0?Math.min(1f,(now-start)/580f):1f;
        c.save();c.translate(getWidth()/2f,getHeight()/2f);
        float scale=Math.min(getWidth(),getHeight())*.00325f;
        c.scale(scale,scale);
        paint.setColor(0xff2bd9c2);paint.setStrokeWidth(3.4f);
        paint.setStyle(Paint.Style.STROKE);
        portion.rewind();contour.getSegment(0,contour.getLength()*Math.min(1,t*1.36f),portion,true);
        c.drawPath(portion,paint);
        if(t>.60f){
            float a=Math.min(1,(t-.60f)*2.5f);
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha((int)(255*a));c.drawPath(cat,paint);
            paint.setColor(0xff14122b);paint.setAlpha((int)(255*a));
            for(int x:new int[]{-13,13}){
                c.save();c.rotate(x<0?-14:14,x,6);
                c.drawRoundRect(x-5,6-10*a,x+5,6+10*a,5,5,paint);c.restore();
            }
        }
        c.restore();
        if(t<1)postInvalidateOnAnimation();
        else if(painted&&!leaving){
            leaving=true;
            animate().alpha(0).setDuration(start<0?0:145).withEndAction(()->{
                if(getParent() instanceof ViewGroup g)g.removeView(this);
            }).start();
        }
    }
}
