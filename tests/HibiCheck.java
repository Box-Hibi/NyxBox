package io.github.boxhibi.nyxbox;

import java.util.HashSet;

public final class HibiCheck {
    public static void main(String[] args) {
        assert HibiWords.track("Busca Me rehúso de Danny Ocean y reprodúcela").equals("me rehuso de danny ocean");
        assert HibiWords.track("Oye Hibi, ponme la canción Suavemente, por favor.").equals("suavemente");
        assert HibiWords.track("Busca metal y ponlo").equals("metal");
        assert HibiWords.track("Reproduce La Bamba").equals("la bamba");
        assert HibiWords.track("busca No me doy por vencido").equals("no me doy por vencido");
        assert HibiWords.shortcut("Pon la siguiente canción").equals("next_song");
        assert HibiWords.shortcut("Reanuda la música").equals("resume_music");
        assert HibiWords.shortcut("Pausa").equals("pause_music");
        assert HibiWords.negative("Oye Hibi, no pongas eso");
        assert HibiWords.score("me rehuso de danny ocean","Me Rehúso","Danny Ocean")==120;
        assert HibiWords.score("metal","Metallica","Otro")==0;
        assert HibiWords.score("la luna","La luna (en vivo)","Ejemplo")>0;
        assert HibiWords.score("luna","Sol","Grupo")==0;
        for(String phrase:new String[]{"Bad Bunny","Pon Bad Bunny","Ponme a Bad Bunny","Pon algo de Bad Bunny","Recomiéndame una canción de Bad Bunny","Hibi, una de Bad Bunny","Pon música de Bad Bunny","Quiero escuchar a Bad Bunny"}){
            assert HibiWords.literal(phrase).equals("bad bunny"):phrase+" -> "+HibiWords.literal(phrase);
            assert HibiWords.shortcut(phrase).isEmpty();
        }
        assert HibiWords.literal("Pon algo de Bad Boni").equals("bad bunny");
        assert HibiWords.artistIs("Anuel","Anuel AA");
        assert !HibiWords.artistIs("bad bunny","Anuel AA");
        assert HibiWords.artistIs("bad bunny","Bad Bunny - Topic");
        assert HibiWords.artistIs("bad bunny","Feid, Bad Bunny");
        assert HibiWords.artistRequest("Pon algo de Bad Bunny");
        assert HibiWords.literal("Siguiente canción").isEmpty();
        assert HibiWords.theme("Pon música para entrenar").equals("música para entrenar");
        assert HibiWords.theme("Algo tranquilo").equals("música tranquila");
        assert HibiWords.theme("Pon algo de Bad Bunny").isEmpty();
        assert HibiVoice.knownArtist("bad bunny");
        for(int i=0;i<20;i++){
            var intro=HibiVoice.onAir("Me Rehúso","Danny Ocean","natural",i,i%3==0);
            assert intro.ipa.length()>3&&intro.ipa.length()<200;
        }
        assert HibiVoice.namePhones("Joshua").equals("ʝˈoʃua");
        assert HibiVoice.namePhones("Ángel").equals("ˈanxel");
        assert HibiVoice.namePhones("abc123").isEmpty();
        for(String mood:new String[]{"soft","natural","up"}){
            var lines=new HashSet<String>();
            for(int turn=0;turn<12;turn++){
                var clip=HibiVoice.line("Joshua",mood,"like",9,turn);
                assert clip.speed>.85f&&clip.speed<1.15f;
                assert clip.ipa.length()<250;
                assert !clip.ipa.contains("Joshua");
                assert !clip.caption.contains("ˈ");
                lines.add(clip.ipa);
            }
            assert lines.size()>=9:lines.size();
        }
        var favorite=HibiVoice.introduce("Joshua","natural","like",10,0,"Me Rehúso","Danny Ocean","",true);
        assert favorite.caption.contains("Joshua")&&favorite.caption.contains("favoritas")&&favorite.caption.contains("Me Rehúso");
        assert favorite.ipa.contains("ˈouʃan");
        var bridge=HibiVoice.introduce("Joshua","soft","artist",11,1,"Todo Fue","Lenín Ramírez","Otra",false);
        assert !bridge.caption.contains("Joshua")&&bridge.caption.contains("Otra")&&bridge.caption.contains("Todo Fue");
        var brief=HibiVoice.introduce("Joshua","up","request",1,0,"Todo Fue","Lenín Ramírez","",false);
        assert brief.caption.equals("Ahí va Todo Fue.");
        var quiet=HibiVoice.introduce("Joshua","soft","discover",0,0,"🌙 <noise>","Artista","",false);
        assert !quiet.caption.contains("noise")&&!quiet.caption.contains("Artista")&&!quiet.caption.contains("favoritas");
        for(String reason:new String[]{"like","artist","return","repeat","discover","request"})
            for(String mood:new String[]{"natural","soft","up"})
                for(int i=0;i<12;i++){
                    var spot=HibiVoice.introduce("Joshua",mood,reason,i,i,"Luna","Grupo","Otra",true);
                    assert spot.ipa.length()<240&&spot.ipa.length()>4;
                    assert !spot.caption.contains("  ")&&!spot.caption.contains("ˈ");
                }
        assert HibiWords.literal("Play music by Bad Bunny").equals("bad bunny");
        assert HibiWords.artistRequest("Play music by Bad Bunny");
        assert HibiWords.shortcut("Next song").equals("next_song");
        assert HibiWords.negative("Don't play this");
        System.out.println("OK DJ Hibi: phrases, Spanish, spoken requests, matching, transport and negation");
    }
}
