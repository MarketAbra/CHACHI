package app.chachi.companero;

import java.time.*;
import java.util.*;
import static app.chachi.companero.Dialogue.Kind.*;

/** Deterministic transcript-level tests; these do not start Android or recognize microphone audio. */
public final class DialogueTest {
    private static final ZoneId Z = ZoneId.of("America/Santiago");
    private static final long NOW = ZonedDateTime.of(2026,12,27,15,10,0,0,Z).toInstant().toEpochMilli();
    private static int checks;
    private static AgendaText.Entry entry(String title,long time){return new AgendaText.Entry(){
        public String title(){return title;}public long time(){return time;}
    };}
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static Dialogue.Reply turn(Dialogue d,String s,Dialogue.Kind k){return turn(d,s,k,false);}
    private static Dialogue.Reply turn(Dialogue d,String s,Dialogue.Kind k,boolean online){
        Dialogue.Reply r=d.accept(s,NOW,online);check(r.kind==k,s+": esperaba "+k+", obtuve "+r.kind+" · "+r.text);return r;
    }
    public static void main(String[] args){
        Dialogue d=new Dialogue(Z);
        check(turn(d,"Hola",SAY).text.contains("Cómo estás"),"saludo natural");
        check(turn(d,"Bien, gracias",SAY).text.contains("Me alegra"),"continuación sin red");
        String nice=turn(d,"Es un bonito día",SAY).text;
        check(nice.contains("¿Has salido a disfrutarlo?")&&!Dialogue.echoes("Es un bonito día",nice),"respuesta natural separada del usuario");
        check(turn(d,"Sí, salí a caminar",SAY).text.contains("paseo"),"mantiene el hilo");
        check(turn(d,"Cuéntame un cuento",SAY).text.startsWith("El reloj"),"empieza el cuento sin menú");
        check(turn(d,"Otro",SAY).text.startsWith("El árbol"),"mantiene el hilo para otro cuento");
        check(turn(d,"Cuéntame un chiste",SAY).text.contains("abeja en el gimnasio"),"cuenta un chiste sin menú");
        check(!turn(d,"Otro, por favor",SAY).text.contains("abeja"),"no repite el chiste");
        String buy="Voy a comprar pan, cigarros, fideos y azúcar. Recuérdame en media hora";
        Dialogue.Reply prompt=turn(d,buy,SAY);
        check(prompt.text.contains("Compras: pan, cigarros, fideos, azúcar"),"extrae cuatro productos con acentos");
        check(prompt.text.contains("15:40")&&prompt.text.contains("¿Lo guardo?"),"lee hora y pide confirmación, sin acción SAVE");

        Dialogue.Reply commit=turn(d,"Sí, guárdalo",SAVE);
        check(commit.at-NOW==30*60_000L,"30 minutos exactos sin arredondear");
        check(commit.text.equals("Compras: pan, cigarros, fideos, azúcar"),"acción contiene solo productos");
        turn(d,"Sí",SAY); // a second confirmation cannot produce a second save
        check(turn(d,"Mañana tengo control médico",SAY,true).text.equals("¿A qué hora tienes el control?"),"pregunta la hora y no envía a proveedor");
        check(turn(d,"Sí",SAY).text.contains("Todavía"),"sí no sustituye la hora");
        String dateReply=turn(d,"A las diez de la mañana",SAY).text;check(dateReply.contains("28 de diciembre de 2026 a las 10:00"),"fecha de mañana sobrevive la aclaración: "+dateReply);
        Dialogue.Reply control=turn(d,"confirmo",SAVE);
        check(control.text.equalsIgnoreCase("control médico"),"acción local confirmada");
        check(turn(d,"¿Qué compromisos tengo mañana?",AGENDA,true).text.contains("manana"),"consulta dirige a agenda local");
        turn(d,"¿Qué tengo hoy?",AGENDA);turn(d,"¿Cuándo tengo control médico?",AGENDA);turn(d,"Muéstrame mis compras",AGENDA);
        List<AgendaText.Entry> saved=Arrays.asList(entry("Nota importante",0),entry(commit.text,commit.at),entry(control.text,control.at));
        check(AgendaText.summary(saved,"que tengo hoy",NOW,Z).contains("15:40"),"consulta local de la compra guardada en el fixture");
        check(AgendaText.summary(saved,"que tengo manana",NOW,Z).contains("control médico"),"consulta local de compromiso futuro");
        check(!AgendaText.summary(saved,"que tengo hoy",NOW,Z).contains("control médico"),"filtro de día no mezcla compras y citas futuras");
        check(AgendaText.summary(saved,"muestrame mis notas",NOW,Z).equals("Nota importante."),"consulta de notas excluye alarmas");
        check(AgendaText.summary(saved,"muéstrame mis compras",NOW,Z).contains("azúcar"),"consulta de compras con productos");
        turn(d,"¿Dónde queda el observatorio de Paranal?",SEARCH,true);
        check(Dialogue.offline(turn(d,"¿Cuándo juega Chile?",SEARCH).kind).contains("Prefiero no inventarlo"),"límite de información sin internet");
        check(Dialogue.offline(CHAT).contains("desactivadas"),"límite de conversación sin internet");
        turn(d,"¿Cuántas lunas tiene Saturno?",SEARCH);
        turn(d,"Me gusta el fútbol",CHAT,true);
        turn(d,"Me gusta el fútbol",SAY);
        turn(d,"Tengo control médico el martes a las diez",SAY,true);
        check(turn(d,"No",SAY).text.contains("no guardé"),"cancelar borra borrador");
        check(turn(d,"Anota una nota: regar las plantas",SAY).text.contains("¿La guardo?"),"nota requiere confirmación");
        check(turn(d,"Sí",SAVE).at==0,"nota sin alarma");
        turn(d,"Compras: pan y leche",SAY);check(turn(d,"Sí",SAVE).text.equals("Compras: pan, leche"),"lista sin hora");
        turn(d,"Recuérdame llamar mañana a las 8:30 de la mañana",SAY);
        check(turn(d,"Sí",SAVE).text.equals("llamar"),"extrae título sin repetir información temporal");
        turn(d,"Mañana tengo control médico",SAY);
        turn(d,"A las 17:30",SAY);
        check(turn(d,"A las 99:00",SAY).text.contains("No pude interpretar"),"cambio incorrecto invalida confirmación anterior");
        check(turn(d,"Sí",SAY).kind!=SAVE,"error al cambiar fecha no guarda el horario anterior");
        check(turn(d,"A las ocho",SAY).text.contains("mañana o en la tarde"),"hora ambigua pide aclaración");
        check(turn(d,"Sí",SAY).kind!=SAVE,"hora ambigua no se guarda");
        check(turn(d,"De la tarde",SAY).text.startsWith("¿Para qué día"),"una fecha anterior inválida no se reutiliza");
        check(turn(d,"Mañana",SAY).text.contains("28 de diciembre de 2026 a las 20:00"),"día nuevo y tarde aclarada");
        check(turn(d,"No",SAY).text.contains("no guardé"),"cancelar hora aclarada");
        turn(d,"Recuérdame llamar a las 17:30",SAY);
        check(turn(d,"Sí",SAY).kind!=SAVE,"sin fecha explícita no se guarda");
        check(turn(d,"Mañana",SAY).text.contains("28 de diciembre de 2026 a las 17:30"),"día posterior conserva hora");
        turn(d,"No",SAY);
        turn(d,"El cumpleaños de mi papá es mañana a las 17:30",SAY);
        check(turn(d,"Sí",SAVE).text.equals("cumpleaños de mi papá"),"cumpleaños reconocido como asunto local");
        turn(d,"Recuérdame en media hora",SAY);turn(d,"Confirma",CHAT); // no título, no guardado
        check(turn(d,"Tengo reunión el 31/02/2027 a las 15:30",SAY).text.contains("No pude interpretar"),"fecha inválida no se normaliza");
        turn(d,"Cancela",SAY);
        check(turn(d,"Tengo control mañana a las 99:00",SAY).text.contains("No pude interpretar"),"hora inválida");
        turn(d,"No",SAY);
        turn(d,"Recuérdame comprar pan en 1 minuto",SAY);
        check(d.accept("Sí",NOW+120_000,false).kind==SAY,"hora ya vencida no se guarda");
        turn(d,buy,SAY);check(d.accept("Sí",NOW+600_000,false).kind!=SAVE,"borrador expira");
        turn(d,buy,SAY);d.clear();check(d.accept("Sí",NOW,false).kind!=SAVE,"no se conserva borrador al limpiar sesión");
        check(Dialogue.privateIntent(buy)&&Dialogue.privateIntent("Mañana tengo control médico")&&Dialogue.privateIntent("¿Cuándo tengo control médico?"),"filtro no permite agenda hacia proveedores");
        check(Dialogue.echoes("Es un bonito día","Te escuché: «Es un bonito día»."),"detecta eco prefijado");
        check(Dialogue.echoes("Es un bonito día","¡Es un bonito día!"),"detecta eco literal");
        System.out.println("Aprobadas "+checks+" comprobaciones de diálogo local (JVM).");
    }
}
