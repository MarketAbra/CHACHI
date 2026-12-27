package app.chachi.companero;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import java.util.Set;
import java.util.function.Consumer;

final class Voice {
    private final Context c;
    private final Handler main=new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean speakReady;
    private final SpeechInput input;
    Voice(Context context){
        c=context.getApplicationContext();input=new SpeechInput(c,main,this::airplane);
        try{tts=new TextToSpeech(c,result->main.post(()->init(result)));}catch(RuntimeException ignored){}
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
        if(!airplane()||!speakReady||tts==null)return false;
        try{return tts.speak(s,TextToSpeech.QUEUE_FLUSH,null,"chachi") == TextToSpeech.SUCCESS; }catch(RuntimeException e){return false;}
    }
    void quiet(){if(tts!=null)try{tts.stop();}catch(RuntimeException ignored){}}
    boolean listening(){return input.listening();}
    void stop(){input.stop();}
    void cancel(){input.cancel();}
    void listen(Consumer<String> state,Consumer<String> text){quiet();input.listen(state,text);}
    void dispose(){cancel();quiet();if(tts!=null){tts.shutdown();tts=null;}speakReady=false;}
}
