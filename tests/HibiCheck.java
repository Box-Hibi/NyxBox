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
        System.out.println("OK DJ Hibi: phrases, Spanish, spoken requests, matching, transport and negation");
    }
}
