package io.github.boxhibi.nyxbox;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.*;
import java.util.*;

/** One foreground utterance per tap. No automatic restarts or background recording. */
final class HibiMic {
    static final int PERMISSION=811;
    private final MainActivity host;
    private SpeechRecognizer recognizer;
    private boolean permissionPending,system,waitingForResume;
    private final Runnable timeout=()->end("Se agotó el tiempo. Toca el micrófono para volver a hablar.");
    HibiMic(MainActivity host){this.host=host;}
    private boolean local(){
        return Build.VERSION.SDK_INT>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(host);
    }
    private String lang="es";
    private LocalDictation capture;
    private boolean custom;
    void listen(boolean useSystem,String language,boolean androidVoice){
        if(!host.visible||host.deck==null||permissionPending)return;
        if(recognizer!=null||capture!=null){end("Micrófono apagado");return;}
        host.hibi.finish();
        system=useSystem;
        lang="en".equals(language)?"en":"es";
        custom=!system&&!androidVoice&&LocalDictation.ready(host,lang);
        try{
            if(!custom&&!system&&!local()){unavailable();return;}
            if(system&&!SpeechRecognizer.isRecognitionAvailable(host)){
                end("No hay servicio de voz. Puedes escribir tu petición.");return;
            }
            if(host.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
                permissionPending=true;
                host.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},PERMISSION);return;
            }
            start();
        }catch(RuntimeException e){permissionPending=false;end("No pude abrir el micrófono. Puedes escribir tu petición.");}
    }
    void permission(boolean granted){
        if(!permissionPending)return;
        permissionPending=false;
        if(!granted){end("Micrófono sin permiso. Puedes escribir o habilitarlo en Ajustes.");return;}
        if(host.visible)start();else waitingForResume=true;
    }
    void resume(){
        if(waitingForResume){waitingForResume=false;start();}
    }
    void pause(){if(recognizer!=null||capture!=null)end("Micrófono apagado");}
    void cancel(){
        waitingForResume=permissionPending=false;
        if(recognizer!=null||capture!=null)end("Micrófono apagado");
    }
    private void unavailable(){
        end("Falta el reconocimiento local para este idioma. Instala el idioma en Android o escribe tu petición.");
        host.event("hibiSystem",true);
    }
    private void end(String message){
        host.main.removeCallbacks(timeout);
        SpeechRecognizer old=recognizer;recognizer=null;
        if(capture!=null){
            capture.cancelled=true;capture=null;
            host.hibi.restoreVolume();
            if(host.deck!=null)host.deck.radio.quiet(false);
            if(host.visible)LocalDictation.tone(host,"close");
        }
        if(old!=null){
            try{old.cancel();}catch(RuntimeException ignored){}
            try{old.destroy();}catch(RuntimeException ignored){}
            host.hibi.restoreVolume();
            if(host.deck!=null)host.deck.radio.quiet(false);
        }
        host.event("hibiListening",false);
        if(!message.isEmpty())host.hibi.status(message);
    }
    private void start(){
        if(!host.visible||host.deck==null)return;
        try{
            if(!custom&&!system&&!local()){unavailable();return;}
            if(custom){
                var job=new LocalDictation();capture=job;
                host.deck.radio.quiet(true);
                host.hibi.lowerVolume(.05f);
                host.event("hibiListening",true);
                host.hibi.status("en".equals(lang)?"Opening microphone…":"Abriendo el micrófono…");
                host.main.postDelayed(timeout,18000);
                String language=lang;
                host.io.execute(()->{
                    String words;
                    try{
                        words=job.listen(host,language,()->host.main.post(()->{
                            if(capture!=job||!host.visible)return;
                            LocalDictation.tone(host,"open");host.hibi.status("en".equals(language)?"Listening…":"Te escucho…");
                        }));
                    }catch(Exception|LinkageError error){words="";}
                    String result=words;
                    host.main.post(()->{
                        if(capture!=job||!host.visible)return;
                        end(result.isEmpty()?("en".equals(language)?"Try again or type a request.":"Vuelve a intentarlo o escribe tu pedido."):"");
                        if(!result.isEmpty())host.event("hibiHeard",result);
                    });
                });
                return;
            }
            final SpeechRecognizer session=system?SpeechRecognizer.createSpeechRecognizer(host):
                SpeechRecognizer.createOnDeviceSpeechRecognizer(host);
            recognizer=session;
            Intent intent=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            Locale locale=Locale.getDefault();
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,lang.equals(locale.getLanguage())?locale.toLanguageTag():"en".equals(lang)?"en-US":"es-ES");
            intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);
            session.setRecognitionListener(new RecognitionListener(){
                private boolean live(){return session==recognizer&&host.visible;}
                private String best(Bundle data){
                    ArrayList<String> list=data==null?null:data.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    return list==null||list.isEmpty()||list.get(0)==null?"":list.get(0).trim();
                }
                @Override public void onReadyForSpeech(Bundle b){if(live())host.hibi.status("Te escucho…");}
                @Override public void onBeginningOfSpeech(){}
                @Override public void onRmsChanged(float db){}
                @Override public void onBufferReceived(byte[] buffer){}
                @Override public void onEndOfSpeech(){if(live())host.hibi.status("Un momento…");}
                @Override public void onEvent(int type,Bundle data){}
                @Override public void onPartialResults(Bundle b){
                    String words=best(b);
                    if(live()&&!words.isEmpty())host.hibi.status(words);
                }
                @Override public void onError(int code){
                    if(!live())return;
                    if(!system&&(code==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED||
                        code==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE||code==SpeechRecognizer.ERROR_CLIENT)){
                        unavailable();return;
                    }
                    end(switch(code){
                        case SpeechRecognizer.ERROR_NO_MATCH,SpeechRecognizer.ERROR_SPEECH_TIMEOUT->"No te entendí. Toca el micrófono y prueba otra vez.";
                        case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS->"Activa el permiso de micrófono en Ajustes.";
                        case SpeechRecognizer.ERROR_RECOGNIZER_BUSY,SpeechRecognizer.ERROR_AUDIO->"El micrófono está ocupado.";
                        default->"No pude reconocer la voz. Puedes escribir tu petición.";
                    });
                }
                @Override public void onResults(Bundle b){
                    if(!live())return;
                    String words=best(b);
                    end(words.isEmpty()?"No escuché ninguna petición.":"");
                    if(!words.isEmpty())host.event("hibiHeard",words);
                }
            });
            host.deck.radio.quiet(true);
            host.hibi.lowerVolume(.05f);
            host.event("hibiListening",true);
            host.hibi.status("Abriendo el micrófono…");
            host.main.postDelayed(timeout,15000);
            session.startListening(intent);
        }catch(RuntimeException e){end("No pude iniciar el dictado. Prueba con el teclado.");}
    }
}
