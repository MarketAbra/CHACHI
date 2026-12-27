package app.chachi.companero;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import java.util.function.Consumer;

final class Voice {
    private final Context c;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final LocalTts tts;
    private final SpeechInput input, onlineVosk;
    Voice(Context context){this(context,null);}
    Voice(Context context,java.util.function.BooleanSupplier previewVisible){
        c=context.getApplicationContext();
        input=new SpeechInput(c,main,this::airplane);
        onlineVosk=previewVisible==null?null:new SpeechInput(c,main,previewVisible,true);
        tts=new LocalTts(c,main,this::airplane);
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
    void speak(String s,Consumer<String> status){tts.speak(s,status);}
    void quiet(){tts.quiet();}
    boolean listening(){return input.listening()||(onlineVosk!=null&&onlineVosk.listening());}
    void stop(){if(onlineVosk!=null&&onlineVosk.listening())onlineVosk.stop();else input.stop();}
    void cancel(){input.cancel();if(onlineVosk!=null)onlineVosk.cancel();}
    void listen(Consumer<String> state,Consumer<String> text){quiet();(airplane()||onlineVosk==null?input:onlineVosk).listen(state,text);}
    void dispose(){cancel();tts.dispose();}
}
