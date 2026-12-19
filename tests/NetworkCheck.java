package io.github.boxhibi.nyxbox;
public final class NetworkCheck {
    public static void main(String[] args){
        var p=new NetworkPolicy();
        assert !p.stalled(0,true,true,2000,2000);
        assert !p.stalled(12000,true,true,2000,2000);
        assert p.stalled(14000,true,true,2000,2000);
        assert !p.stalled(15000,true,false,2000,8000);
        assert !p.stalled(29000,false,false,2000,8000);
        assert !p.stalled(45000,true,true,2000,10000);
        assert !p.stalled(59000,true,true,2000,12000);
        assert p.stalled(73000,true,false,2000,12000);
        assert !NetworkPolicy.economy(false,true,2000000,10000,false);
        assert NetworkPolicy.economy(false,true,160000,10000,false);
        assert NetworkPolicy.economy(false,true,2000000,10000,true);
        assert !NetworkPolicy.economy(false,false,160000,10000,true);
        assert NetworkPolicy.warmBytes(true,false,15000,30000,1500000)==98304;
        assert NetworkPolicy.warmBytes(true,false,1000,30000,1500000)==0;
        assert NetworkPolicy.warmBytes(true,false,16000,30000,100000)==0;
        assert NetworkPolicy.warmBytes(false,true,15000,30000,1500000)==0;
        System.out.println("OK: stall at 2 s, pause, progress, bitrate and metered prefetch");
    }
}
