package io.github.boxhibi.nyxbox;

/** Decisions in bits/s and milliseconds. No Android dependencies. */
final class NetworkPolicy {
    static boolean economy(boolean low,boolean auto,long estimate,int networkKbps,boolean recentStall){
        if(low)return true;
        if(!auto)return false;
        return recentStall || estimate>0 && estimate<550_000 || networkKbps>0 && networkKbps<650;
    }
    static int warmBytes(boolean metered,boolean saver,long ahead,long remaining,long estimate){
        boolean buffered=remaining>0&&remaining<=ahead+600;
        if(remaining<1000||!buffered&&ahead<(saver?26000:13000))return 0;
        if(metered)return !buffered&&(estimate<550000||ahead<22000)?0:192*1024;
        return saver?192*1024:512*1024;
    }
    private long lastMs=-1,position=-1,buffer=-1;
    void reset(){lastMs=-1;position=-1;buffer=-1;}
    boolean stalled(long now,boolean eligible,boolean buffering,long pos,long buffered){
        if(!eligible){reset();return false;}
        if(lastMs<0 || pos!=position || buffering && buffered>buffer+250){
            lastMs=now;position=pos;buffer=buffered;return false;
        }
        if(now-lastMs<(pos==0?16000:7500))return false;
        reset();return true;
    }
}
