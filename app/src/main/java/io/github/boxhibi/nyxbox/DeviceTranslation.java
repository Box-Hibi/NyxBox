package io.github.boxhibi.nyxbox;

import android.content.Context;
import android.icu.util.ULocale;
import android.view.translation.*;
import java.util.*;
import java.util.function.Consumer;

final class DeviceTranslation {
    static void run(Context c,String from,String text,Consumer<String> result){
        TranslationManager svc=c.getSystemService(TranslationManager.class);
        var source=new TranslationSpec(new ULocale(from),TranslationSpec.DATA_FORMAT_TEXT);
        var target=new TranslationSpec(new ULocale("es"),TranslationSpec.DATA_FORMAT_TEXT);
        var executor=c.getMainExecutor();
        svc.createOnDeviceTranslator(new TranslationContext.Builder(source,target).build(),executor,translator->{
            if(translator==null){result.accept("");return;}
            try{
                String[] lines=text.split("\n",-1);
                List<TranslationRequestValue> values=new ArrayList<>();
                for(String s:lines)values.add(TranslationRequestValue.forText(s.isEmpty()?" ":s));
                TranslationRequest req=new TranslationRequest.Builder().setTranslationRequestValues(values).build();
                translator.translate(req,null,executor,response->{
                    try{
                        var entries=response.getTranslationResponseValues();
                        List<String> translated=new ArrayList<>();
                        for(int i=0;i<lines.length;i++){
                            var entry=entries.get(i);
                            if(!lines[i].isEmpty()&&(entry==null||entry.getText()==null)){result.accept("");return;}
                            translated.add(lines[i].isEmpty()?"":entry.getText().toString().replace('\n',' '));
                        }
                        result.accept(String.join("\n",translated));
                    }finally{translator.destroy();}
                });
            }catch(Exception e){translator.destroy();result.accept("");}
        });
    }
}
