package io.github.boxhibi.nyxbox;

import java.util.*;

/** Curated phonemes for Kokoro's Spanish voice. Keep the copy paired with its pronunciation. */
final class HibiVoice {
    private static final String[][] OPEN={
        {"Buenos días","bwˈenos ðˈias"},{"Buenas tardes","bwˈenas tˈaɾðes"},
        {"Buenas noches","bwˈenas nˈotʃes"},{"Hola","ˈola"},{"Qué gusto tenerte por aquí","kˈe ɣˈusto tenˈeɾte poɾ akˈi"},
        {"Ey","ˈei"}
    };
    private static final String[][] LINES={
        {"Soy DJ Hibi. Hoy empiezo con una que va contigo.","sˈoi di ʝˈei ˈibi. ˈoi empjˈeso kon ˈuna ke βˈa kontˈiɣo."},
        {"Te propongo algo. Dale unos segundos a esta canción.","te pɾopˈoŋɡo ˈalɣo. dˈale ˈunos seɣˈundos a ˈesta kansjˈon."},
        {"Tengo una para ti. A ver qué te parece.","tˈeŋɡo ˈuna paɾa tˈi. a βˈeɾ kˈe te paɾˈese."},
        {"¿Qué tal si arrancamos con esta?","kˈe tˈal si araŋkˈamos kon ˈesta?"},
        {"Tú disfruta. Yo me encargo de la música.","tˈu ðisfɾˈuta. ʝˈo me eŋkˈaɾɣo ðe la mˈusika."},
        {"A veces basta una canción para cambiar el día. Vamos con esta.","a βˈeses βˈasta ˈuna kansjˈon paɾa kambjˈaɾ el dˈia. bˈamos kon ˈesta."},
        {"Aquí DJ Hibi. ¿Todo listo? ¡Vamos allá!","akˈi di ʝˈei ˈibi. tˈoðo lˈisto? bˈamos aʝˈa!"},
        {"Atención a este comienzo. ¡Dale!","atensjˈon a ˈeste komjˈenso. dˈale!"},
        {"¿Le damos un giro a tu día? ¡Escucha esto!","le ðˈamos un xˈiɾo a tu ðˈia? eskˈutʃa ˈesto!"},
        {"Sin prisa. Vamos a dejar que suene la música.","sin pɾˈisa. bˈamos a ðexˈaɾ ke swˈene la mˈusika."},
        {"Tómate un momento. Esta va para ti.","tˈomate un momˈento. ˈesta βˈa paɾa tˈi."},
        {"Qué bueno que estés aquí. Te dejo con esta canción.","kˈe βwˈeno ke estˈes akˈi. te ðˈexo kon ˈesta kansjˈon."},
        {"Encontré esta entre tus favoritas. ¿Te acuerdas?","eŋkontɾˈe ˈesta ˈentɾe tus faβoɾˈitas. te akwˈeɾðas?"},
        {"Ya has escuchado a este artista. Vamos con otra de sus canciones.","ʝˈa as eskutʃˈaðo a ˈeste aɾtˈista. bˈamos kon ˈotɾa ðe sus kansjˈones."},
        {"Por lo que has escuchado últimamente, creo que esta te va a gustar.","poɾ lo ke as eskutʃˈaðo ˈultimamˌente, kɾˈeo ke ˈesta te βˈa a ɣustˈaɾ."}
    };
    final String ipa,caption;
    final float speed;
    HibiVoice(String ipa,String caption,float speed){
        this.ipa=ipa;this.caption=caption;this.speed=speed;
    }
    static HibiVoice line(String raw,String mood,String reason,int hour,int turn){
        int i=Math.floorMod(turn,12);
        int day=hour>=5&&hour<12?0:hour>=12&&hour<19?1:2;
        int opener=switch(i%4){case 0->day;case 1->3;case 2->5;default->4;};
        boolean calm="soft".equals(mood),up="up".equals(mood);
        int n=calm?9+i%3:up?6+i%3:i%6;
        if(i==1||i==6){
            n=switch(reason){case "like"->12;case "artist"->13;case "taste"->14;default->n;};
        }
        if(i==9&&!"".equals(reason))n=14;
        String name=raw.trim().split("\\s+")[0], phones=namePhones(name);
        boolean use=!phones.isEmpty()&&i%4!=3;
        String text=OPEN[opener][0]+(use?", "+name:"")+". "+LINES[n][0];
        String ipa=OPEN[opener][1]+(use?", "+phones:"")+". "+LINES[n][1];
        return new HibiVoice(ipa,text,(calm?.92f:up?1.065f:1f)+(i%3-1)*.015f);
    }
    // Text and phonemes are built together. Missing or noisy credits never go to the announcer.
    private static final class Part {
        final String text,phones;
        Part(String text,String phones){this.text=text;this.phones=phones;}
        Part then(Part tail){return new Part(text+tail.text,phones+tail.phones);}
        boolean present(){return !phones.isEmpty();}
    }
    private static Part p(String text,String ipa){return new Part(text,ipa);}
    private static final Part NONE=p("",""), STOP=p(".",".");
    private static String known(String word){
        return switch(word.toLowerCase(Locale.ROOT)){
            case "anuel","anuel aa"->"anwˈel dˈoβle ˈa";
            case "ozuna"->"osˈuna";
            case "arcangel","arcángel"->"aɾkˈanxel";
            case "myke towers"->"mˈaik tˈaweɾs";
            case "bad bunny"->"bˈad bˈani";
            case "danny ocean"->"dˈani ˈouʃan";
            case "karol g"->"kˈaɾol xˈe";
            case "j balvin"->"xˈota βˈalβin";
            case "rauw alejandro"->"rˈau alexˈandɾo";
            case "daddy yankee"->"dˈadi ʝˈaŋki";
            case "feid"->"fˈeid";
            case "shakira"->"ʃakˈiɾa";
            case "quevedo"->"keβˈeðo";
            case "peso pluma"->"pˈeso plˈuma";
            case "enrique iglesias"->"enrˈike iɣlˈesjas";
            case "luis miguel"->"lwˈis miɣˈel";
            case "lenín ramírez","lenin ramirez"->"lenˈin ramˈiɾes";
            case "me rehúso"->"me reˈuso";
            case "todo fue"->"tˈoðo fwˈe";
            case "la canción"->"la kansjˈon";
            case "ojitos lindos"->"oxˈitos lˈindos";
            case "taylor swift"->"tˈeiloɾ swˈift";
            case "billie eilish"->"bˈili ˈailiʃ";
            case "the weeknd"->"ðe wˈikend";
            case "bruno mars"->"bɾˈuno mˈaɾs";
            case "linkin park"->"lˈiŋkin pˈaɾk";
            case "metallica"->"metˈalika";
            case "coldplay"->"kˈouldplei";
            case "lady gaga"->"lˈeidi ɡˈaɡa";
            default->"";
        };
    }
    static boolean knownArtist(String name){
        return switch(name){
            case "me rehuso","todo fue","la cancion","ojitos lindos"->false;
            default->!known(name).isEmpty();
        };
    }
    private static Part credit(String raw){
        if(raw==null||raw.length()>120)return NONE;
        String s=raw.trim().replaceAll("\\s+"," ").replaceFirst("(?i) - topic$","").trim();
        if(s.isEmpty()||s.length()>36||s.matches("(?iu)(artista|artista desconocido|desconocido|unknown( artist)?|various artists|sin t.tulo|varios artistas|.*(?:vevo|oficial|official|lyrics))"))return NONE;
        String alias=known(s);
        if(!alias.isEmpty())return p(s,alias);
        if(!s.matches("[a-zA-ZáéíóúüñÁÉÍÓÚÜÑ ]+"))return NONE;
        String[] words=s.toLowerCase(Locale.ROOT).split(" ");
        if(words.length>6)return NONE;
        StringJoiner phrase=new StringJoiner(" ");
        for(String w:words){
            String sound=switch(w){
                case "el","la","los","las","un","de","del","en","me","te","tu","se","es","por","a","o","mi","con","su","que"->w.equals("que")?"ke":w;
                case "y"->"i";
                case "yo"->"ʝˈo";
                case "no"->"nˈo";
                case "sin"->"sin";
                case "hoy"->"ˈoi";
                case "fue"->"fwˈe";
                case "amor"->"amˈoɾ";
                case "the","and","you","for","your","my","ft","feat","remix","dj","music","live","video"->"";
                default->namePhones(w);
            };
            if(sound.isEmpty())return NONE;
            phrase.add(sound);
        }
        return p(s,phrase.toString());
    }
    private static Part welcome(String raw,int hour,int turn){
        String first=raw.trim().split("\\s+")[0],phon=namePhones(first);
        int day=hour>=5&&hour<12?0:hour>=12&&hour<19?1:2;
        int ix=switch(turn%3){case 1->5;case 2->3;default->day;};
        Part open=p(OPEN[ix][0],OPEN[ix][1]);
        if(!phon.isEmpty())open=open.then(p(", "+first,", "+phon));
        return open.then(STOP).then(p(" "," "));
    }
    static HibiVoice introduce(String name,String mood,String reason,int hour,int turn,
                               String title,String artist,String previous,boolean greet){
        Part song=credit(title),by=credit(artist),before=credit(previous);
        if(song.text.equalsIgnoreCase(by.text))by=NONE;
        boolean brief="request".equals(reason);
        Part hello=greet&&!brief?welcome(name,hour,turn):NONE;
        Part who=by.present()?p("de ","de ").then(by):NONE;
        Part selection=song.present()?song:by;
        Part cue;
        if(brief){
            cue=switch(turn%3){
                case 0->p("Ahí va","aˈi βˈa");
                case 1->p("Va, aquí tienes","bˈa, akˈi tjˈenes");
                default->p("Claro, vamos con","klˈaɾo, bˈamos kon");
            };
            if(selection.present())cue=cue.then(p(" "," ")).then(selection);
            else cue=p("¡Va! Aquí la tienes","bˈa! akˈi la tjˈenes");
        }else if("artist".equals(reason)&&by.present()&&song.present()&&before.present()
                &&!before.text.equalsIgnoreCase(song.text)&&before.text.length()+artist.length()+title.length()<60){
            cue=p("Después de ","despwˈes ðe ").then(before).then(p(", me quedé con ganas de más ",", me keðˈe kon ɣˈanas ðe mˈas "))
                .then(by).then(p(". Va ",". bˈa ")).then(song);
        }else if("artist".equals(reason)&&by.present()){
            cue=p("¿Seguimos con ","seɣˈimos kon ").then(by)
                .then(p("? ","? ")).then(song.present()?p("Esta se llama ","ˈesta se ʝˈama ").then(song):
                      p("Te tengo otra","te tˈeŋɡo ˈotɾa"));
        }else if("return".equals(reason)){
            cue=selection.present()?p("¿Te acuerdas de ","te akwˈeɾðas ðe ").then(selection)
                    .then(p("? Hace rato que no sonaba por aquí","? ˈase rˈato ke no sonˈaβa poɾ akˈi")):
                p("Mira lo que encontré. Hace rato que no sonaba por aquí","mˈiɾa lo ke eŋkontɾˈe. ˈase rˈato ke no sonˈaβa poɾ akˈi");
        }else if("like".equals(reason)){
            cue=switch(turn%3){
                case 0->p("Me fui a tus favoritas y mira lo que encontré","me fwˈi a tus faβoɾˈitas i mˈiɾa lo ke eŋkontɾˈe");
                case 1->p("Esta ya tiene tu corazón. A ver si te la sabes","ˈesta ʝˈa tjˈene tu koɾasˈon. a βˈeɾ si te la sˈaβes");
                default->p("De todas las que guardaste, hoy me quedo con esta","de tˈoðas las ke ɣwaɾðˈaste, ˈoi me kˈeðo kon ˈesta");
            };
            if(song.present())cue=cue.then(p(". ",". ")).then(song);
            if(by.present())cue=cue.then(song.present()?p(", de ",", de "):p(". Suena ",". swˈena ")).then(by);
        }else if("repeat".equals(reason)&&selection.present()){
            cue=p("Por aquí ya sonó ","poɾ akˈi ʝˈa sonˈo ").then(selection)
                 .then(p(". ¿Le damos otra vuelta?",". le ðˈamos ˈotɾa βwˈelta?"));
        }else if(selection.present()){
            cue=switch(mood){
                case "soft"->p("Quédate un ratito por aquí. Te quiero poner ","kˈeðate un ratˈito poɾ akˈi. te kjˈeɾo ponˈeɾ ");
                case "up"->p("A ver, ¿qué tal si le subimos un poquito? ¡Va ","a βˈeɾ, kˈe tˈal si le suβˈimos un pokˈito? bˈa ");
                default->switch(turn%4){
                    case 0->p("Andaba buscando con qué arrancar y me quedé con ","andˈaβa βuskˈando kon kˈe araŋkˈaɾ i me keðˈe kon ");
                    case 1->p("Oye, ¿ya escuchaste esta? Se viene ","ˈoʝe, ʝˈa eskutʃˈaste ˈesta? se βjˈene ");
                    case 2->p("Tengo una que quiero que escuches. Va ","tˈeŋɡo ˈuna ke kjˈeɾo ke eskˈutʃes. bˈa ");
                    default->p("Vamos a cambiar un poquito el aire con ","bˈamos a kambjˈaɾ un pokˈito el ˈaiɾe kon ");
                };
            };
            cue=cue.then(selection);
            if(song.present()&&who.present())cue=cue.then(p(", ",", ")).then(who);
            if("up".equals(mood))cue=cue.then(p("!","!"));
        }else{
            int start="soft".equals(mood)?9:"up".equals(mood)?6:1;
            int n=start+turn%3;
            cue=p(LINES[n][0],LINES[n][1]);
        }
        if(!cue.text.endsWith(".")&&!cue.text.endsWith("!")&&!cue.text.endsWith("?"))cue=cue.then(STOP);
        Part result=hello.then(cue);
        float pace="soft".equals(mood)?.94f:"up".equals(mood)?1.065f:.995f;
        return new HibiVoice(result.phones,result.text,pace+(turn%3-1)*.012f);
    }
    static HibiVoice onAir(String raw,String artist,String mood,int turn,boolean middle){
        Part by=credit(artist),song=credit(raw);
        Part intro;
        if(middle){
            intro=switch(turn%4){
                case 0->p("Sigues con Hibi. Te dejo disfrutar esta parte.","sˈiɣes kon ˈibi. te ðˈexo ðisfɾutˈaɾ ˈesta pˈaɾte.");
                case 1->p("Si te gusta esta, guárdala en favoritas.","si te ɣˈusta ˈesta, ɡwˈaɾðala en faβoɾˈitas.");
                case 2->p("¿Qué te parece esta? Te escucho cuando quieras.","kˈe te paɾˈese ˈesta? te eskˈutʃo kwˈando kjˈeɾas.");
                default->by.present()?p("Esto es ","ˈesto es ").then(by).then(p(", y tú estás con Hibi.",", i tˈu estˈas kon ˈibi.")):
                    p("Soy Hibi. Gracias por estar aquí.","sˈoi ˈibi. ɡɾˈasjas poɾ estˈaɾ akˈi.");
            };
        }else if(!song.present()&&!by.present()){
            int i=new int[]{1,3,4,7,10,11}[turn%6];
            intro=p(LINES[i][0],LINES[i][1]);
        }else{
            Part selection=song.present()?song:by;
            intro=switch(turn%6){
                case 0->p("Ahora suena ","aˈoɾa swˈena ").then(selection);
                case 1->by.present()?p("Seguimos con ","seɣˈimos kon ").then(by):
                    p("Vamos con ","bˈamos kon ").then(song);
                case 2->p("A ver qué te parece ","a βˈeɾ kˈe te paɾˈese ").then(selection);
                case 3->p("Aquí, en tu radio. ","akˈi, en tu rˈaðjo. ").then(selection);
                case 4->p("Escucha cómo empieza ","eskˈutʃa kˈomo empjˈesa ").then(selection);
                default->p("Va ","bˈa ").then(selection);
            };
            if(turn%3==0&&song.present()&&by.present()&&!song.text.equalsIgnoreCase(by.text))
                intro=intro.then(p(", de ",", de ")).then(by);
            intro=intro.then(STOP);
        }
        float rate="up".equals(mood)?1.072f:"soft".equals(mood)?.944f:1.014f;
        return new HibiVoice(intro.phones,intro.text,rate+((turn%5)-2)*.012f);
    }
    static String namePhones(String raw){
        String s=raw.toLowerCase(Locale.ROOT);
        if(!s.matches("[a-záéíóúñü]{2,18}"))return "";
        switch(s){
            case "joshua":case "josua":return "ʝˈoʃua";
            case "anthony":return "ˈantoni";
            case "hibi":return "ˈibi";
            case "miguel":return "miɣˈel";
            case "jose":return "xosˈe";
            case "david":return "daβˈið";
        }
        s=s.replaceAll("gu(?=[eiéí])","ɡ").replace("ü","u").replace("qu","k")
            .replace("ch","tʃ").replace("ll","ʝ").replace("sh","ʃ").replace("h","")
            .replaceAll("g(?=[eiéí])","x").replace("g","ɡ").replace("j","x")
            .replaceAll("c(?=[eiéí])","s").replace("c","k").replace("z","s")
            .replace("ñ","ɲ").replace("v","b").replaceAll("y$","i").replace("y","ʝ")
            .replaceAll("(?<![rnls])r(?!r)","ɾ").replace("rr","r").replaceFirst("^ɾ","r");
        int stress=-1;
        ArrayList<Integer> vowels=new ArrayList<>();
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            if("áéíóú".indexOf(ch)>=0)stress=i;
            if("aeiouáéíóú".indexOf(ch)<0)continue;
            if(i>0&&"aeiou".indexOf(s.charAt(i-1))>=0&&("iu".indexOf(ch)>=0||"iu".indexOf(s.charAt(i-1))>=0)){
                if("iu".indexOf(ch)<0)vowels.set(vowels.size()-1,i);
            }else vowels.add(i);
        }
        if(vowels.isEmpty())return "";
        if(stress<0)stress=vowels.get(Math.max(0,vowels.size()-(s.matches(".*[aeiouns]")?2:1)));
        return (s.substring(0,stress)+"ˈ"+s.substring(stress)).replace('á','a').replace('é','e')
            .replace('í','i').replace('ó','o').replace('ú','u');
    }
}
