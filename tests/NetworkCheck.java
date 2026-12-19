package io.github.boxhibi.nyxbox;
public final class NetworkCheck {
    public static void main(String[] args){
        var p=new NetworkPolicy();
        assert !p.stalled(0,true,true,2000,2000);
        assert !p.stalled(6000,true,true,2000,2000);
        assert p.stalled(8000,true,true,2000,2000);
        assert !p.stalled(15000,true,false,2000,8000);
        assert !p.stalled(29000,false,false,2000,8000);
        assert !p.stalled(45000,true,true,2000,10000);
        assert !p.stalled(59000,true,true,2000,12000);
        assert p.stalled(73000,true,false,2000,12000);
        assert !NetworkPolicy.economy(false,true,2000000,10000,false);
        assert NetworkPolicy.economy(false,true,160000,10000,false);
        assert NetworkPolicy.economy(false,true,2000000,10000,true);
        assert !NetworkPolicy.economy(false,false,160000,10000,true);
        assert NetworkPolicy.warmBytes(true,false,24000,30000,1500000)==192*1024;
        assert NetworkPolicy.warmBytes(true,false,1000,30000,1500000)==0;
        assert NetworkPolicy.warmBytes(true,false,16000,30000,100000)==0;
        assert NetworkPolicy.warmBytes(false,true,15000,30000,1500000)==0;
        assert NetworkPolicy.warmBytes(false,false,15000,150000,2500000)==512*1024;
        assert NetworkPolicy.warmBytes(false,true,6500,6500,210000)==192*1024;
        System.out.println("OK: stall at 2 s, pause, progress, bitrate and metered prefetch");
    }
}
