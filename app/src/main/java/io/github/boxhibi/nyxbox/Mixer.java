package io.github.boxhibi.nyxbox;

import android.media.MediaPlayer;
import org.json.JSONObject;

/** Per-player gain. The game, other apps and the system media stream are never modified. */
final class Mixer {
    private final Deck deck;
    private int normal,game,bed;
    private boolean gaming,keys;
    private float speech=1f,mic=1f,ending=1f;
    MediaPlayer speaker;
    Mixer(Deck deck){
        this.deck=deck;
        normal=clip(deck.prefs.getInt("level",100));
        game=clip(deck.prefs.getInt("gameLevel",25));
        bed=clip(deck.prefs.getInt("musicBed",11));
        gaming=deck.prefs.getBoolean("gaming",false);
        keys=deck.prefs.getBoolean("localKeys",false);
        apply();
    }
    private static int clip(int value){return Math.max(0,Math.min(100,value));}
    int level(){return gaming?game:normal;}
    boolean localKeys(){return keys;}
    JSONObject state()throws Exception{
        return new JSONObject().put("level",level()).put("game",gaming).put("bed",bed).put("keys",keys);
    }
    void adjust(int delta){
        change(clip(level()+delta));
        deck.notifyUi("NyxBox · "+level()+" %");
    }
    private void change(int value){
        if(gaming)game=value;else normal=value;
        deck.prefs.edit().putInt(gaming?"gameLevel":"level",value).apply();
        apply();notifyLevel();
    }
    void update(JSONObject data){
        if(data.has("level")){change(clip(data.optInt("level",level())));return;}
        gaming=data.optBoolean("game",gaming);
        keys=data.optBoolean("keys",keys);
        bed=Math.min(55,clip(data.optInt("bed",bed)));
        deck.prefs.edit().putBoolean("gaming",gaming).putBoolean("localKeys",keys).putInt("musicBed",bed).apply();
        apply();notifyLevel();
    }
    private void notifyLevel(){
        deck.bubble.refresh();
        try{if(deck.ui!=null)deck.ui.event("mixer",state());}catch(Exception ignored){}
    }
    void speech(float fraction){speech=fraction;apply();}
    void finish(float fraction){ending=fraction;apply();}
    void capture(float fraction){mic=fraction;apply();}
    void attach(MediaPlayer voice){speaker=voice;apply();}
    void detach(MediaPlayer voice){if(speaker==voice)speaker=null;}
    private void apply(){
        float gain=level()/100f;
        deck.player.setVolume(gain*ending*mic*(bed/100f+(1-bed/100f)*speech));
        if(speaker!=null)try{speaker.setVolume(gain,gain);}catch(IllegalStateException ignored){}
    }
}
