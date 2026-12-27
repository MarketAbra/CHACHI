package app.chachi.companero;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class GroqProvider implements ChatProvider {
    static final String MODEL="openai/gpt-oss-20b";
    static final String ENDPOINT="https://api.groq.com/openai/v1/chat/completions";
    @Override public String label(){return "Groq";}
    static String messageForStatus(int code){
        if(code==401||code==403)return "Groq no aceptó la clave. Revísala en Ajustes de IA.";
        if(code==429)return "Se alcanzó el límite de Groq. Intenta más tarde. CHACHI local sigue disponible.";
        if(code==402)return "Groq no permite esta consulta con la cuenta actual. No agregues un medio de pago para probar CHACHI.";
        if(code==404||code==410)return "Este modelo ya no está disponible en Groq. Puedes seguir usando CHACHI local.";
        return "Groq no pudo completar la consulta ("+code+"). Puedes seguir usando CHACHI local.";
    }
    static byte[] payload(String q) throws JSONException {
        return new JSONObject().put("model",MODEL).put("reasoning_effort","low").put("max_completion_tokens",1024)
            .put("messages",new JSONArray()
                .put(new JSONObject().put("role","system").put("content",PublicQuery.INSTRUCTION))
                .put(new JSONObject().put("role","user").put("content",q))).toString().getBytes(StandardCharsets.UTF_8);
    }
    @Override public String complete(String q,String key,OnlineCall call)throws Exception {
        if(PublicQuery.reject(q)!=null||!PublicQuery.validKey(key))throw new ProviderFailure("Consulta o clave Groq no válida.",false);
        call.check();
        HttpsURLConnection c=(HttpsURLConnection)new URL(ENDPOINT).openConnection();
        try{
            call.attach(c);c.setInstanceFollowRedirects(false);c.setConnectTimeout(5500);c.setReadTimeout(9500);
            c.setRequestMethod("POST");c.setDoOutput(true);c.setUseCaches(false);
            c.setRequestProperty("Authorization","Bearer "+key);
            c.setRequestProperty("Content-Type","application/json; charset=utf-8");c.setRequestProperty("Accept","application/json");
            byte[] data=payload(q);c.setFixedLengthStreamingMode(data.length);
            call.check();try(OutputStream out=c.getOutputStream()){call.check();out.write(data);}
            int status=c.getResponseCode();if(status<200||status>=300)throw new ProviderFailure(messageForStatus(status),ProviderFailure.recoverableStatus(status));
            try(InputStream in=c.getInputStream()){
                ByteArrayOutputStream body=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;
                while((n=in.read(buf))!=-1){call.check();if(body.size()+n>131072)throw new IOException("Respuesta demasiado grande");body.write(buf,0,n);}
                try {
                String reply=new JSONObject(new String(body.toByteArray(),StandardCharsets.UTF_8)).getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content","").trim();
                if(reply.isEmpty())throw new ProviderFailure("Groq no devolvió un texto para mostrar.",true);
                return reply.length()>3000?reply.substring(0,3000)+"…":reply;
                }catch(JSONException e){throw new ProviderFailure("Groq devolvió una respuesta no válida.",true);}
            }
        }finally{call.close();}
    }
}
