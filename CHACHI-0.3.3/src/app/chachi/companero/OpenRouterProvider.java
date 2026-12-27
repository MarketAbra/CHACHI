package app.chachi.companero;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** Only the documented zero-cost router, with no paid fallback, plug-ins or tools. */
final class OpenRouterProvider implements ChatProvider {
    static final String MODEL="openrouter/free";
    static final String ENDPOINT="https://openrouter.ai/api/v1/chat/completions";
    static boolean validKey(String key){return key!=null&&key.matches("sk-or-v1-[A-Za-z0-9_-]{20,180}");}
    @Override public String label(){return "OpenRouter Free";}
    static byte[] payload(String q)throws JSONException {
        return new JSONObject().put("model",MODEL).put("max_tokens",512).put("stream",false)
            .put("provider",new JSONObject().put("data_collection","deny"))
            .put("messages",new JSONArray().put(new JSONObject().put("role","system").put("content",PublicQuery.INSTRUCTION))
                                      .put(new JSONObject().put("role","user").put("content",q))).toString().getBytes(StandardCharsets.UTF_8);
    }
    @Override public String complete(String q,String key,OnlineCall call)throws Exception {
        if(PublicQuery.reject(q)!=null||!validKey(key))throw new ProviderFailure("Consulta o clave OpenRouter no válida.",false);
        call.check();HttpsURLConnection c=(HttpsURLConnection)new URL(ENDPOINT).openConnection();
        try{
            call.attach(c);c.setInstanceFollowRedirects(false);c.setConnectTimeout(5500);c.setReadTimeout(9500);
            c.setRequestMethod("POST");c.setDoOutput(true);c.setUseCaches(false);
            c.setRequestProperty("Authorization","Bearer "+key);
            c.setRequestProperty("Content-Type","application/json; charset=utf-8");c.setRequestProperty("Accept","application/json");
            byte[] data=payload(q);c.setFixedLengthStreamingMode(data.length);
            call.check();try(OutputStream out=c.getOutputStream()){call.check();out.write(data);}
            int status=c.getResponseCode();
            if(status<200||status>=300)throw new ProviderFailure(status==429?"OpenRouter Free alcanzó su cuota.":status==401||status==403?"OpenRouter no aceptó la clave o su política de datos.":"OpenRouter Free no respondió correctamente ("+status+").",ProviderFailure.recoverableStatus(status));
            try(InputStream in=c.getInputStream()){
                ByteArrayOutputStream body=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;
                while((n=in.read(buf))!=-1){call.check();if(body.size()+n>131072)throw new IOException("Respuesta demasiado grande");body.write(buf,0,n);}
                try{
                    String reply=new JSONObject(new String(body.toByteArray(),StandardCharsets.UTF_8)).getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content","").trim();
                    if(reply.isEmpty())throw new ProviderFailure("OpenRouter Free no devolvió texto.",true);
                    return reply.length()>3000?reply.substring(0,3000)+"…":reply;
                }catch(JSONException e){throw new ProviderFailure("OpenRouter Free devolvió una respuesta no válida.",true);}
            }
        }finally{call.close();}
    }
}
