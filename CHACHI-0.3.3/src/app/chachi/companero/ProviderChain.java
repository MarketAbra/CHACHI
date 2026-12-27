package app.chachi.companero;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.function.Consumer;

final class ProviderChain {
    static final class Option {
        final ChatProvider provider;
        final String key;
        Option(ChatProvider provider,String key){this.provider=provider;this.key=key;}
    }
    static String complete(String query,List<Option> authorized,OnlineCall call,Consumer<String> attempting)throws Exception {
        if(PublicQuery.reject(query)!=null)throw new ProviderFailure("No se envió la consulta: contiene información que debe permanecer local.",false);
        String last="No hay un proveedor gratuito y autorizado disponible. Sigue usando CHACHI local.";
        int n=0;
        for(Option o:authorized){
            if(n++>=2)break;
            call.check();attempting.accept(o.provider.label());
            try{return o.provider.complete(query,o.key,call);}
            catch(ProviderFailure e){last=e.getMessage();if(!e.recoverable)throw e;}
            catch(SocketTimeoutException e){call.check();last="El servicio tardó demasiado. CHACHI local sigue disponible.";}
            catch(InterruptedIOException e){throw e;}
            catch(IOException e){call.check();last="No se pudo conectar con la IA. CHACHI local sigue disponible.";}
        }
        throw new ProviderFailure(last,false);
    }
}
