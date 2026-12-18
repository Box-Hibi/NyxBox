package io.github.boxhibi.nyxbox;

import android.os.SystemClock;
import androidx.media3.common.C;
import androidx.media3.exoplayer.audio.TeeAudioProcessor;
import java.nio.*;
import java.util.Arrays;

/** Logarithmic frequency bank on decoded samples. No microphone or session capture. */
final class Meter implements TeeAudioProcessor.AudioBufferSink {
    private final float[] samples=new float[2048];
    private final double[] coeff=new double[32];
    private final float[] window=new float[2048];
    private int stride,cursor;
    volatile boolean listening;
    volatile int[] levels=new int[32];
    volatile long captured;
    @Override public void flush(int rate,int channels,int encoding){
        stride=encoding==C.ENCODING_PCM_16BIT?channels*2:0;
        cursor=0;Arrays.fill(samples,0);levels=new int[32];
        for(int k=0;k<32;k++)coeff[k]=2*Math.cos(2*Math.PI*Math.min(rate*.45,50*Math.pow(300,k/31.0))/rate);
        for(int n=0;n<2048;n++)window[n]=(float)(.5-.5*Math.cos(2*Math.PI*n/2047));
    }
    @Override public void handleBuffer(ByteBuffer source){
        if(stride<=0||!listening)return;
        ByteBuffer b=source.duplicate().order(ByteOrder.nativeOrder());
        for(int p=b.position();p+stride<=b.limit();p+=stride){
            float mono=0;
            for(int c=0;c<stride;c+=2)mono+=b.getShort(p+c);
            samples[cursor++ & 2047]=mono/(stride*16384f);
        }
        long now=SystemClock.elapsedRealtime();
        if(now-captured<46)return;
        int[] out=new int[32];
        for(int k=0;k<32;k++){
            double a=0,b1=0,q=coeff[k];
            for(int n=0;n<2048;n++){
                double v=window[n]*samples[(cursor+n)&2047]+q*a-b1;
                b1=a;a=v;
            }
            double energy=Math.max(0,a*a+b1*b1-q*a*b1);
            out[k]=(int)Math.min(100,Math.max(0,100+14*Math.log10(energy/(512*512)+1e-10)));
        }
        levels=out;captured=now;
    }
}
