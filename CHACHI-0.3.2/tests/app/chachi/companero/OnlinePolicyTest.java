package app.chachi.companero;

import java.nio.charset.StandardCharsets;
import org.json.*;

public final class OnlinePolicyTest {
    private static int n;
    private static void check(boolean p,String s){if(!p)throw new AssertionError(s);n++;}
    public static void main(String[] args)throws Exception {
        for(String s:new String[]{"Hola, ¿cómo estás?","¿Cuál es la táctica del fútbol?","Cuéntame un cuento de un perro","Explícame las mareas","¿Qué pasó hoy en el fútbol?"})check(PublicQuery.reject(s)==null,"consulta pública permitida: "+s);
        for(String s:new String[]{"Mi cita de mañana a las 15:30","Agrega zanahorias a la lista de compras","Quiero ver mi lista de compras","Muéstrame mis notas","Recuérdame llamar","Guarda una nota","mi teléfono es 123456789","me llamo Félix","consulta nombre@example.org","mi dirección privada","Dónde está mi agenda","Cuéntame algo sobre\u202Etexto","  ","gsk_"+"x".repeat(30),"x".repeat(481)})check(PublicQuery.reject(s)!=null,"bloqueo de privacidad: "+s);
        check(PublicQuery.validKey("gsk_"+"A".repeat(40)),"formato de ejemplo sintético");check(!PublicQuery.validKey("example-key"),"rechaza formato ajeno");
        String input="Un cuento con \"comillas\"\ny ñ";
        JSONObject json=new JSONObject(new String(GroqProvider.payload(input),StandardCharsets.UTF_8));
        check(json.keySet().equals(java.util.Set.of("messages","model","reasoning_effort","max_completion_tokens")),"payload sin otros datos, sin herramientas");
        check(json.getString("model").equals("openai/gpt-oss-20b"),"modelo fijo");
        JSONArray messages=json.getJSONArray("messages");check(messages.length()==2,"solo instrucción fija y consulta; sin historia");
        check(messages.getJSONObject(0).getString("content").equals(PublicQuery.INSTRUCTION),"instrucción fija no personalizada");
        check(messages.getJSONObject(1).getString("role").equals("user")&&messages.getJSONObject(1).getString("content").equals(input),"consulta intacta con codificación JSON");
        OnlineCall job=new OnlineCall();check(!job.cancelled(),"solicitud nueva");job.cancel();check(job.cancelled(),"cancelación");
        try{job.check();throw new AssertionError("no frenó solicitud");}catch(java.io.InterruptedIOException expected){n++;}
        check(GroqProvider.messageForStatus(429).contains("límite"),"cuota no simula respuesta");
        check(GroqProvider.messageForStatus(401).contains("clave"),"401 diagnóstico seguro");
        System.out.println(n+" pruebas JVM del modo IA: privacidad, payload real, formato, cancelación y errores.");
    }
}
