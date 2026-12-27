package app.chachi.companero;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.json.JSONObject;

public final class ControllerTest {
    static final ZoneId Z=ZoneId.of("America/Santiago");
    static final long T=ZonedDateTime.of(2026,12,27,14,0,0,0,Z).toInstant().toEpochMilli();
    static int n;
    static void check(boolean x,String name){if(!x)throw new AssertionError(name);n++;}
    static AgendaText.Entry e(String title,long time){return new AgendaText.Entry(){public String title(){return title;}public long time(){return time;}};}
    static ChatProvider fake(String label,Exception error){return new ChatProvider(){public String label(){return label;}
        public String complete(String text,String key,OnlineCall call)throws Exception{call.check();if(error!=null)throw error;return label+" respondió";}};}
    static List<ProviderChain.Option> pair(ChatProvider a,ChatProvider b){return List.of(new ProviderChain.Option(a,"mock-a"),new ProviderChain.Option(b,"mock-b"));}
    public static void main(String[] args)throws Exception{
        for(String q:List.of("¿Qué tengo mañana?","Agrega zanahorias a la lista","Muéstrame mis notas","¿Cuándo es mi próxima cita?","Cuéntame un cuento","¿Qué anoté sobre jardín?","¿Qué sabes de mí?")){
            ChachiController.Decision d=ChachiController.decide(new Dialogue(Z),q,T,true);
            check(d.route==ChachiController.Route.LOCAL,"local primero: "+q);
        }
        for(String q:List.of("Inventa un cuento sobre un perro","Cuéntame un cuento de piratas","Inventa un cuento sobre el último partido de Colo Colo","Explícame las mareas")){
            check(ChachiController.decide(new Dialogue(Z),q,T,true).route==ChachiController.Route.OFFER_PUBLIC_SEND,"requiere autorización: "+q);
            check(ChachiController.decide(new Dialogue(Z),q,T,false).route!=ChachiController.Route.OFFER_PUBLIC_SEND,"sin proveedor: "+q);
        }
        for(String question:List.of("Chachi, ¿qué tiempo hará mañana?","¿Cuándo jugó Colo Colo por última vez?","Dime el último partido de Colo Colo","¿Cuáles son las últimas noticias de Chile?","¿Qué pasó hoy en el fútbol?")){
            for(boolean connected:new boolean[]{false,true}){
                ChachiController.Decision d=ChachiController.decide(new Dialogue(Z),question,T,connected);
                check(d.route==ChachiController.Route.LOCAL&&d.reply.kind==Dialogue.Kind.SAY&&d.reply.text.contains("No puedo comprobar"),"no promete datos en vivo: "+question);
            }
        }
        check(ChachiController.decide(new Dialogue(Z),"Chachi, ¿qué tengo mañana?",T,true).reply.kind==Dialogue.Kind.AGENDA,"vocativo: consulta local");
        check(ChachiController.decide(new Dialogue(Z),"Chachi, cuéntame un cuento",T,true).reply.kind==Dialogue.Kind.SAY,"vocativo: cuento local");
        Dialogue shopping=new Dialogue(Z);
        check(ChachiController.decide(shopping,"¡Chachi! Agrega zanahorias a la lista",T,true).reply.kind==Dialogue.Kind.SAY,"vocativo: pide confirmación");
        check(shopping.accept("Sí",T,true).kind==Dialogue.Kind.SAVE,"compra con vocativo solo se guarda al confirmar");
        check(ChachiController.decide(new Dialogue(Z),"Chachi, anota una nota: jardín",T,true).route==ChachiController.Route.LOCAL,"vocativo: nota no sale");
        check(ChachiController.decide(new Dialogue(Z),"Chachi, explícame las mareas",T,true).route==ChachiController.Route.OFFER_PUBLIC_SEND,"vocativo: pregunta general no bloqueada");
        for(String q:List.of("¿Qué tengo pendiente?","Chachi, ¿qué pendientes tengo?","Mis pendientes")){
            ChachiController.Decision d=ChachiController.decide(new Dialogue(Z),q,T,true);
            check(d.route==ChachiController.Route.LOCAL&&d.reply.kind==Dialogue.Kind.AGENDA,"pendientes se resuelven en agenda: "+q);
            check(PublicQuery.reject(q)!=null,"pendientes bloqueados también en el filtro remoto");
        }
        check(ChachiController.decide(new Dialogue(Z),"¿Cuál es mi apellido?",T,true).route!=ChachiController.Route.OFFER_PUBLIC_SEND,"dato personal no derivado");
        check(AgendaText.overlapsPrivate("Cuéntame sobre el dentista maceta azul",List.of(e("Nota: dentista maceta azul",0))),"fragmento existente denegado");
        check(!AgendaText.overlapsPrivate("Explica los colores",List.of(e("Nota: dentista maceta azul",0))),"no adjunta ni bloquea inocuo");
        String next=AgendaText.summary(List.of(e("Cita B",T+120000),e("Cita A",T+60000),e("Mi nota",0)),"cuando es mi proxima cita",T,Z);
        check(next.contains("Cita A")&&!next.contains("Cita B"),"próxima cita única incluso si la lista no está ordenada");
        check(AgendaText.summary(List.of(e("Maceta del jardín",0),e("El control",T+1000)),"que anote sobre jardin",T,Z).contains("jardín"),"recuerdo desde notas");
        check(AgendaText.summary(List.of(e("Maceta",0)),"que anote sobre futbol",T,Z).contains("No encontré"),"ausencia de memoria no inventada");
        String q="Cuéntame una historia";List<String> log=new ArrayList<>();
        check(ProviderChain.complete(q,pair(fake("A",null),fake("B",null)),new OnlineCall(),log::add).startsWith("A")&&log.equals(List.of("A")),"principal exitoso, respaldo no llamado");
        log.clear();check(ProviderChain.complete(q,pair(fake("A",new ProviderFailure("cuota",true)),fake("B",null)),new OnlineCall(),log::add).startsWith("B")&&log.equals(List.of("A","B")),"respaldo al agotar cuota");
        log.clear();try{ProviderChain.complete(q,pair(fake("A",new ProviderFailure("clave",false)),fake("B",null)),new OnlineCall(),log::add);throw new AssertionError();}catch(ProviderFailure expected){check(log.equals(List.of("A")),"error no recuperable no reenvía a tercero");}
        log.clear();try{ProviderChain.complete("mis notas",pair(fake("A",null),fake("B",null)),new OnlineCall(),log::add);throw new AssertionError();}catch(ProviderFailure expected){check(log.isEmpty(),"privado nunca alcanza adaptadores");}
        log.clear();OnlineCall call=new OnlineCall();call.cancel();try{ProviderChain.complete(q,pair(fake("A",null),fake("B",null)),call,log::add);throw new AssertionError();}catch(java.io.InterruptedIOException expected){check(log.isEmpty(),"cancelación impide ambos envíos");}
        JSONObject request=new JSONObject(new String(OpenRouterProvider.payload(q),StandardCharsets.UTF_8));
        check(request.getString("model").equals("openrouter/free")&&!request.has("plugins")&&!request.has("models")&&!request.has("tools"),"solo enrutador gratuito sin complementos ni servicio pago");
        check(request.getJSONObject("provider").getString("data_collection").equals("deny"),"filtro adicional de privacidad");
        check(request.getJSONArray("messages").length()==2&&request.getJSONArray("messages").getJSONObject(1).getString("content").equals(q),"una sola consulta");
        check(ProviderFailure.recoverableStatus(429)&&ProviderFailure.recoverableStatus(503)&&!ProviderFailure.recoverableStatus(401),"clasificación real de códigos");
        System.out.println(n+" pruebas CHACHI primero, política local y respaldo aprobadas.");
    }
}
