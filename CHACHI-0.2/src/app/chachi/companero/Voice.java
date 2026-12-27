package app.chachi.companero;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

final class Voice {
    private final Context c;
    private final Handler main=new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean speakReady;
    private SpeechRecognizer recognizer;
    private Runnable deadline;
    Voice(Context context){
        c=context.getApplicationContext();
        try{tts=new TextToSpeech(c,result->main.post(()->init(result)));}catch(RuntimeException ignored){}
    }
    boolean online(){
        try{
            ConnectivityManager m=c.getSystemService(ConnectivityManager.class); Network n=m.getActiveNetwork();
            NetworkCapabilities k=n==null?null:m.getNetworkCapabilities(n);
            return k!=null && k.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && k.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        }catch(RuntimeException e){return false;}
    }
    @SuppressWarnings("deprecation") boolean airplane(){
        try{
            if(Settings.Global.getInt(c.getContentResolver(),Settings.Global.AIRPLANE_MODE_ON,0)!=1)return false;
            WifiManager w=c.getSystemService(WifiManager.class); if(w==null||w.getWifiState()!=WifiManager.WIFI_STATE_DISABLED)return false;
            ConnectivityManager m=c.getSystemService(ConnectivityManager.class); if(m==null)return false;
            for(Network n:m.getAllNetworks()){
                NetworkCapabilities k=m.getNetworkCapabilities(n);
                if(k!=null && (k.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)||k.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)||k.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)||k.hasTransport(NetworkCapabilities.TRANSPORT_VPN)))return false;
            }
            return true;
        }catch(RuntimeException e){return false;}
    }
    private void init(int s){
        try{
            if(s!=TextToSpeech.SUCCESS||tts==null)return;
            android.speech.tts.Voice chosen=tts.getDefaultVoice();
            if(!localUS(chosen)){
                chosen=null; Set<android.speech.tts.Voice> all=tts.getVoices();
                if(all!=null)for(android.speech.tts.Voice v:all)if(localUS(v)){
                    if(chosen==null||v.getQuality()>chosen.getQuality()||v.getQuality()==chosen.getQuality()&&v.getName().compareTo(chosen.getName())<0)chosen=v;
                }
            }
            speakReady=chosen!=null && tts.setVoice(chosen)==TextToSpeech.SUCCESS;
            if(speakReady)tts.setSpeechRate(0.92f);
        }catch(RuntimeException ignored){ speakReady=false; }
    }
    private boolean localUS(android.speech.tts.Voice v){return v!=null && !v.isNetworkConnectionRequired() && v.getLocale().getLanguage().equals("es") && v.getLocale().getCountry().equals("US") && (v.getFeatures()==null||!v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED));}
    boolean speak(String s){
        if(!speakReady || tts==null)return false;
        try{return tts.speak(s,TextToSpeech.QUEUE_FLUSH,null,"chachi") == TextToSpeech.SUCCESS; }catch(RuntimeException e){return false;}
    }
    void quiet(){if(tts!=null)try{tts.stop();}catch(RuntimeException ignored){}}
    boolean listening(){return recognizer!=null;}
    void stop(){if(recognizer!=null)try{recognizer.stopListening();}catch(RuntimeException e){cancel();}}
    void cancel(){
        SpeechRecognizer old=recognizer;recognizer=null;
        if(old!=null){try{old.cancel();}catch(RuntimeException ignored){}try{old.destroy();}catch(RuntimeException ignored){}}
        if(deadline!=null){main.removeCallbacks(deadline);deadline=null;}
    }
    void listen(Consumer<String> state,Consumer<String> text){
        cancel(); quiet();
        if(!airplane()){state.accept("Por privacidad, usa modo avión con Wi-Fi apagado para hablar. Con internet puedes escribir.");return;}
        try{
            if(!SpeechRecognizer.isOnDeviceRecognitionAvailable(c)){state.accept("Este teléfono no ofrece el reconocedor local. Puedes escribir.");return;}
            SpeechRecognizer active=SpeechRecognizer.createOnDeviceSpeechRecognizer(c);recognizer=active;
            active.setRecognitionListener(new RecognitionListener(){
                @Override public void onReadyForSpeech(Bundle p){if(recognizer==active)state.accept("Te escucho…");}
                @Override public void onBeginningOfSpeech(){}
                @Override public void onRmsChanged(float x){}
                @Override public void onBufferReceived(byte[] b){}
                @Override public void onEndOfSpeech(){if(recognizer==active)state.accept("Entendiendo tu frase…");}
                @Override public void onError(int code){if(recognizer==active){cancel();state.accept("No pude reconocer la frase sin conexión ("+code+"). Puedes intentar otra vez o escribir.");}}
                @Override public void onResults(Bundle b){
                    if(recognizer!=active)return;
                    boolean safe=airplane(); cancel();
                    if(!safe){state.accept("Se interrumpió la escucha porque cambió la conexión.");return;}
                    ArrayList<String> a=b==null?null:b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if(a==null||a.isEmpty())state.accept("No entendí la frase. Intenta otra vez.");else text.accept(a.get(0));
                }
                @Override public void onPartialResults(Bundle b){}
                @Override public void onEvent(int a,Bundle b){}
            });
            Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"es-US").putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false);
            long begin=android.os.SystemClock.elapsedRealtime();
            deadline=new Runnable(){@Override public void run(){
                if(recognizer!=active)return;
                if(!airplane()){cancel();state.accept("Se interrumpió la escucha porque cambió la conexión.");}
                else if(android.os.SystemClock.elapsedRealtime()-begin>=20000){cancel();state.accept("La escucha terminó. Pulsa Hablar para intentarlo otra vez.");}
                else main.postDelayed(this,200);
            }};
            active.startListening(i);main.postDelayed(deadline,200);
        }catch(RuntimeException e){ cancel();state.accept("No se pudo abrir el reconocedor local. Puedes escribir."); }
    }
    void dispose(){cancel();quiet();if(tts!=null){tts.shutdown();tts=null;}speakReady=false;}
}
