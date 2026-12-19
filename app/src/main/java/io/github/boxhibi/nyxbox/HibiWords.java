package io.github.boxhibi.nyxbox;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.*;

/** Spanish commands with deterministic handling of track names and negation. */
final class HibiWords {
    private static final Pattern PREFIX=Pattern.compile(
        "^(?:(?:por favor|oye|(?:dj )?hibi|quiero que|puedes|podrias) +)*"+
        "(?:play music by|play songs by|play something by|play|find|search for|busca(?:me|r|s)?|ponme a sonar|pon(?:me|er)?|reproduc(?:e|eme|ir)|reproduzcas|toca(?:me)?|quiero (?:escuchar|oir)) +"+
        "(?:(?:la |una )?(?:cancion|musica|pista|rola|tema)(?: que se llama| llamada)? +)?");
    private static final Pattern END=Pattern.compile(
        "(?: +(?:y +)?(?:reproduc(?:e|ela|elo|ir|irla|irlo)|ponla|ponlo|hazla sonar|dale play|por favor|ahora mismo))+$");
    static String clean(String text){
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
            .replaceAll("\\p{M}+","").replaceAll("[^a-z0-9]+"," ").trim();
    }
    static boolean negative(String q){
        return clean(q).matches("^(?:(?:oye|dj|hibi|por favor) )*(?:do not|don t|cancel|no|nunca|cancelar?|detente)(?: .*|$)");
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
        if(q.matches("(?:pause|pause music|pause the music|pausa|pausala|pausar|para la musica|pausa la musica)"))return "pause_music";
        if(q.matches("(?:resume|resume music|continue|continua|continuar|reanuda|reproduce|dale play|play|sigue|reanuda la musica)"))return "resume_music";
        if(q.matches("(?:(?:pasa a |pon |reproduce )?(?:la )?siguiente(?: cancion)?|skip|next|next song|skip this song|salta|saltala)"))return "next_song";
        if(q.matches("previous|previous song|go back"))return "previous_song";
        if(q.matches("(?:vuelve a |pon |reproduce )?(?:la )?anterior(?: cancion)?"))return "previous_song";
        if(q.matches("(?:surprise me|play music|new mix|play something|cambia (?:de )?(?:ambiente|musica|ritmo)|otra mezcla|recomiendame|pon(?:me)? (?:algo|musica|otra|algo nuevo|algo para mi)|sorprendeme)"))return "recommend_song";
        return "";
    }
    // Preserve a literal request before routing open-ended commands to the model.
    static String literal(String query){
        String q=clean(query).replaceFirst("^(?:(?:oye|dj|hibi|por favor) +)*","");
        if(q.isEmpty()||negative(q)||!shortcut(q).isEmpty())return "";
        if(q.matches("^(sube el volumen|baja el volumen|adelanta|atrasa|salta|retrocede|avanza|ve a|mueve|ir a|busca el minuto) .*"))return "";
        String t=track(q);
        if(t.isEmpty())t=q;
        t=t.replaceFirst("^(?:recomiendame |quiero |dame )?(?:algo |una |temas |canciones |(?:una )?cancion |musica |lo (?:nuevo|mejor) )?(?:del (?:grupo|artista|cantante) |de |del |a )","")
           .replaceFirst("^(?:musica |canciones |algo )?(?:del artista |de |a )","")
           .replaceFirst("^(?:ponme |pon |busca |quiero escuchar |recomiendame )","")
           .replaceFirst("^(?:una |algo |musica |canciones |una cancion )de ","")
           .replaceFirst(" por favor$","").trim();
        return switch(t){
            case "bad boni","bad bani","bad buni","bad buny","bat bunny","bad bunny oficial"->"bad bunny";
            case "anuel doble a","anuel a a"->"anuel aa";
            default->t.isEmpty()?q:t;
        };
    }
    static String theme(String raw){
        String q=clean(raw).replaceFirst("^(?:(?:oye|dj|hibi|por favor|pon|ponme|quiero|escuchar|reproduce|busca|musica|algo|una mezcla|canciones) +)*","").replaceFirst(" por favor$","");
        return switch(q){
            case "workout","workout music","play workout music","para entrenar","de gimnasio","para el gym","para hacer ejercicio","para correr"->"música para entrenar";
            case "study music","play study music","para estudiar","para concentrarme","para leer"->"instrumental para estudiar";
            case "relaxing music","play relaxing music","tranquilo","tranquila","para relajarme","relajante","tranqui"->"música tranquila";
            case "party music","play party music","para bailar","de fiesta","para una fiesta"->"fiesta latina";
            case "rock","rock en espanol","reggaeton","salsa","bachata","hip hop","metal","pop latino","reggaeton de los 2000"->q;
            default->"";
        };
    }
    static boolean artistRequest(String raw){
        return clean(raw).matches("play (?:music|songs|something) by .+")||clean(raw).matches(".*\\b(?:una|algo|musica|canciones|cancion|tema|temas|lo mejor|lo nuevo) de .+")
            ||clean(raw).matches(".*\\b(?:pon|ponme|escuchar|reproduce) a .+");
    }
    static boolean artistIs(String raw,String artist){
        String q=clean(raw);
        if(q.isEmpty())return false;
        String a=clean(artist).replaceFirst(" (?:topic|oficial|official|vevo)$","");
        if(q.equals(a)||q.equals("anuel")&&a.equals("anuel aa"))return true;
        for(String credit:artist.split("(?i)\\s*(?:,|&|;|\\s+(?:feat\\.?|ft\\.?|x|y|con)\\s+)\\s*"))
            if(clean(credit).equals(q))return true;
        return false;
    }
    static int score(String query,String title,String artist){
        String q=clean(query),t=clean(title),a=clean(artist);
        if(t.isEmpty()||q.isEmpty())return 0;
        if(q.equals(t+" de "+a)||q.equals(t+" "+a)||q.equals(a+" "+t))return 120;
        if(q.equals(a))return 115;
        if(artistIs(q,artist))return 112;
        if(q.equals(t))return 110;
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
