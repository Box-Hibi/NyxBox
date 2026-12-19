package io.github.boxhibi.nyxbox;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.*;

/** Spanish commands with deterministic handling of track names and negation. */
final class HibiWords {
    private static final Pattern PREFIX=Pattern.compile(
        "^(?:(?:por favor|oye|(?:dj )?hibi|quiero que|puedes|podrias) +)*"+
        "(?:busca(?:me|r|s)?|ponme a sonar|pon(?:me|er)?|reproduc(?:e|eme|ir)|reproduzcas|toca(?:me)?|quiero (?:escuchar|oir)) +"+
        "(?:(?:la |una )?(?:cancion|musica|pista|rola|tema)(?: que se llama| llamada)? +)?");
    private static final Pattern END=Pattern.compile(
        "(?: +(?:y +)?(?:reproduc(?:e|ela|elo|ir|irla|irlo)|ponla|ponlo|hazla sonar|dale play|por favor|ahora mismo))+$");
    static String clean(String text){
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
            .replaceAll("\\p{M}+","").replaceAll("[^a-z0-9]+"," ").trim();
    }
    static boolean negative(String q){
        return clean(q).matches("^(?:(?:oye|dj|hibi|por favor) )*(?:no|nunca|cancelar?|detente)(?: .*|$)");
    }
    static String track(String query){
        String q=clean(query);
        Matcher m=PREFIX.matcher(q);
        if(!m.find())return "";
        q=END.matcher(q.substring(m.end())).replaceFirst("").trim();
        return q.matches("(?:la |una |el )?(?:siguiente|anterior|musica|cancion|otra|algo|lo que quieras|algo nuevo|algo para mi|tema)(?: cancion)?")?"":q;
    }
    static String shortcut(String query){
        String q=clean(query).replaceFirst("^(?:(?:oye|dj|hibi|por favor) +)*","").replaceFirst(" por favor$","");
        if(q.matches("(?:pausa|pausala|pausar|para la musica|pausa la musica)"))return "pause_music";
        if(q.matches("(?:continua|continuar|reanuda|reproduce|dale play|play|sigue|reanuda la musica)"))return "resume_music";
        if(q.matches("(?:(?:pasa a |pon |reproduce )?(?:la )?siguiente(?: cancion)?|salta|saltala)"))return "next_song";
        if(q.matches("(?:vuelve a |pon |reproduce )?(?:la )?anterior(?: cancion)?"))return "previous_song";
        if(q.matches("(?:recomiendame(?: .*)?|pon(?:me)? (?:algo|musica|otra|algo nuevo|algo para mi)|sorprendeme)"))return "recommend_song";
        return "";
    }
    static int score(String query,String title,String artist){
        String q=clean(query),t=clean(title),a=clean(artist);
        if(t.isEmpty()||q.isEmpty())return 0;
        if(q.equals(t+" de "+a)||q.equals(t+" "+a)||q.equals(a+" "+t))return 120;
        if(q.equals(t))return 110;
        if(q.equals(a))return 100;
        if((" "+t+" ").contains(" "+q+" "))return 90;
        String hay=" "+t+" "+a+" ";
        int words=0;
        for(String w:q.split(" ")){
            if(w.equals("de")||w.equals("por"))continue;
            if(!hay.contains(" "+w+" "))return 0;
            words++;
        }
        return words>0?80:0;
    }
}
