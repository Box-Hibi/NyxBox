package io.github.boxhibi.nyxbox;

/** Decisions in bits/s and milliseconds. No Android dependencies. */
final class NetworkPolicy {
    static boolean economy(boolean low,boolean auto,long estimate,int networkKbps,boolean recentStall){
        if(low)return true;
        if(!auto)return false;
        return recentStall || estimate>0 && estimate<550_000 || networkKbps>0 && networkKbps<650;
    }
    static int warmBytes(boolean metered,boolean saver,long ahead,long remaining,long estimate){
        if(saver || ahead<8000 && remaining>ahead+500)return 0;
        if(!metered)return 384*1024;
        if(estimate<900_000 || remaining>45_000 || remaining<3500)return 0;
        return 96*1024;
    }
    private long lastMs=-1,position=-1,buffer=-1;
    void reset(){lastMs=-1;position=-1;buffer=-1;}
    boolean stalled(long now,boolean eligible,boolean buffering,long pos,long buffered){
        if(!eligible){reset();return false;}
        if(lastMs<0 || pos!=position || buffering && buffered>buffer+250){
            lastMs=now;position=pos;buffer=buffered;return false;
        }
        if(now-lastMs<(pos==0?22000:13000))return false;
        reset();return true;
    }
}
