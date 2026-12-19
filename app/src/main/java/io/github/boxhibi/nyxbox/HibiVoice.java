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
