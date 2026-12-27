package app.chachi.companero;

import android.content.Context;
import android.net.*;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** One approved turn. No agenda, memories, transcriptions or history are read here. */
final class OnlineAssistant {
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"chachi-ia");t.setDaemon(true);return t;});
    private final Context context;
    private final AiConfig config;
    private final Handler main=new Handler(Looper.getMainLooper());
    private OnlineCall active;
    OnlineAssistant(Context c,AiConfig config){context=c.getApplicationContext();this.config=config;}
    boolean connected(){ConnectivityManager cm=context.getSystemService(ConnectivityManager.class);if(cm==null)return false;
        NetworkCapabilities n=cm.getNetworkCapabilities(cm.getActiveNetwork());return n!=null&&n.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);}
    void cancel(){OnlineCall job=active;active=null;if(job!=null){job.cancel();new Thread(job::close,"chachi-cancelar-ia").start();}}
    void send(String approved,List<AiConfig.Id> consent,Consumer<String> status,Consumer<String> reply,Consumer<String> failed){
        if(PublicQuery.reject(approved)!=null){failed.accept("CHACHI no envió la consulta porque parece privada.");return;}
        if(!connected()){failed.accept("Sin Internet. No se envió nada; puedes seguir usando agenda, notas y compras.");return;}
        cancel();OnlineCall call=new OnlineCall();active=call;
        // Intersect consent with the current configuration; never add a recipient after approval.
        List<AiConfig.Id> allowed=config.allowed();List<AiConfig.Id> chosen=new ArrayList<>();
        for(AiConfig.Id id:consent)if(allowed.contains(id)&&!chosen.contains(id))chosen.add(id);
        if(chosen.isEmpty()){active=null;failed.accept("La IA está desactivada. No se envió nada.");return;}
        main.postDelayed(()->{if(active==call){cancel();failed.accept("La consulta tardó demasiado. CHACHI sigue disponible en modo local.");}},34000);
        WORK.execute(()->{
            String generated=null,error=null;
            try{
                List<ProviderChain.Option> options=new ArrayList<>();
                for(AiConfig.Id id:chosen){call.check();String key;try{key=config.key(id);}catch(Exception unreadable){continue;}
                    if(id.valid(key))options.add(new ProviderChain.Option(id.provider,key));}
                generated=ProviderChain.complete(approved,options,call,name->main.post(()->{if(active==call)status.accept("CHACHI está consultando por Internet · "+name+"…");}));
            }catch(ProviderFailure e){error=e.getMessage();}catch(Exception e){error="La consulta no se pudo completar. CHACHI local sigue disponible.";}
            String finalReply=generated,finalError=error;
            main.post(()->{if(active!=call||call.cancelled())return;active=null;if(finalReply==null)failed.accept(finalError);else reply.accept(finalReply);});
        });
    }
}
