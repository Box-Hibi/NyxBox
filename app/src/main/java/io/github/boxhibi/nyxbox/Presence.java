package io.github.boxhibi.nyxbox;

final class Presence {
    private final Deck deck;
    private boolean active,loaded;
    private String current="";
    Presence(Deck d){deck=d;}
    private static native void publish(long appId,String title,String artist);
    private static native void clear();
    private static native void callbacks();
    final Runnable pump=new Runnable(){public void run(){
        if(!active)return;
        callbacks();deck.main.postDelayed(this,250);
    }};
    boolean available(){
        if(!deck.getString(R.string.discord_client_id).matches("[0-9]{16,18}|[1-8][0-9]{18}"))return false;
        if(!loaded)try{System.loadLibrary("nyxdiscord");loaded=true;}catch(LinkageError e){return false;}
        return true;
    }
    void update(){
        if(!deck.getSharedPreferences("community",0).getBoolean("presence",false)||!deck.player.isPlaying()||!available()){shutdown();return;}
        if(current.equals(deck.current()))return;
        var meta=deck.player.getMediaMetadata();
        current=deck.current();
        publish(Long.parseLong(deck.getString(R.string.discord_client_id)),String.valueOf(meta.title),String.valueOf(meta.artist));
        if(!active){active=true;pump.run();}
    }
    void shutdown(){
        if(!active)return;
        deck.main.removeCallbacks(pump);active=false;current="";clear();callbacks();
    }
}
