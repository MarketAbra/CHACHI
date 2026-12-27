package app.chachi.companero;

import java.time.*;
import java.util.*;
import static app.chachi.companero.Dialogue.Kind.*;

public final class PatchTest {
    private static final ZoneId CL=ZoneId.of("America/Santiago");
    private static final long NOW=ZonedDateTime.of(2026,12,27,7,0,0,0,CL).toInstant().toEpochMilli();
    private static int n;
    private static void check(boolean v,String label){if(!v)throw new AssertionError(label);n++;}
    private static Dialogue.Reply send(Dialogue d,String s){return d.accept(s,NOW,false);}
    private static AgendaText.Entry entry(String title,int hours){return new AgendaText.Entry(){
        public String title(){return title;}public long time(){return NOW+hours*3_600_000L;}
    };}
    public static void main(String[] args){
        Dialogue d=new Dialogue(CL);
        for(String cancel:new String[]{"No","No quiero","No quiero guardarlo","Cancela","No, gracias","Mejor no","Olvídalo","Descártalo","Déjalo así","Espera, prefiero cancelar","Sí, pero no lo guardes","No lo agendes todavía","No estoy seguro"}){
            check(send(d,"Anota una nota: maceta azul").text.contains("¿La guardo?"),"borrador nuevo con "+cancel);
            check(send(d,cancel).text.contains("no guardé"),"cancelación: "+cancel);
            check(send(d,"Sí").kind!=SAVE,"sí no revive la nota: "+cancel);
        }
        check(send(d,"Sí, guárdalo").kind!=SAVE,"sin nueva solicitud");
        check(send(d,"Anota una nota: maceta nueva").kind!=SAVE,"nueva nota prepara");
        check(send(d,"Confirmo").text.equals("maceta nueva"),"nueva nota se confirma");
        check(send(d,"Confirmo").kind!=SAVE,"confirmación no se duplica");
        for(String part:new String[]{"en la mañana","de la mañana","por la mañana","a la mañana","AM"}){
            check(send(d,"Hoy tengo control médico a las ocho").text.contains("mañana o en la tarde"),"pregunta AM/PM");
            check(send(d,"Sí").kind!=SAVE,"confirmación sin hora resuelta");
            Dialogue.Reply preview=send(d,part);
            check(preview.text.contains("27 de diciembre de 2026 a las 08:00"),"hora del día no modifica fecha: "+part+" → "+preview.text);
            Dialogue.Reply save=send(d,"Sí");check(save.kind==SAVE&&save.at==NOW+3_600_000L,"se guarda el mismo día: "+part);
        }
        check(send(d,"Pasado mañana tengo una cita a las ocho").text.contains("mañana o en la tarde"),"día a futuro");
        check(send(d,"por la tarde").text.contains("29 de diciembre de 2026 a las 20:00"),"cualificador no cambia pasado mañana");
        check(send(d,"Mañana").text.equals("¿A qué hora?"),"cambio de día descarta hora anterior");
        check(send(d,"Sí").kind!=SAVE,"no guarda con hora heredada");
        check(send(d,"a las 16:30").text.contains("28 de diciembre de 2026 a las 16:30"),"confirma el día nuevo y la hora nueva");
        check(send(d,"mejor a otra hora").text.contains("Descarté"),"cambio incompleto descarta el borrador");
        check(send(d,"Sí").kind!=SAVE,"no se reutiliza confirmación anterior");
        check(send(d,"Tengo una cita el 28/12/2026 o el 29/12/2026 a las 17:30").text.contains("seguridad"),"dos fechas no eligen la primera");
        check(send(d,"a las 17:30").text.contains("¿Para qué día?"),"dato ambiguo no conserva primera fecha");
        check(send(d,"Sí").kind!=SAVE,"sin fecha única no guarda");
        send(d,"cancela");
        check(send(d,"Tengo cita mañana a las 17:30 o a las 18:30").text.contains("seguridad"),"dos horas no eligen una");
        check(send(d,"Sí").kind!=SAVE,"ambiguo no guarda");
        send(d,"cancela");
        check(send(d,"Recuérdame mirar la ventana en 5 minutos o en 10 minutos").text.contains("seguridad"),"dos plazos no eligen uno");
        check(send(d,"Sí").kind!=SAVE,"plazos ambiguos sin guardado");
        send(d,"cancela");
        check(send(d,"Hoy tengo una cita a las ocho en la mañana").text.contains("27 de diciembre de 2026 a las 08:00"),"día y hora en una frase");
        check(send(d,"Sí").kind==SAVE,"confirmación expresa en un turno nuevo");
        check(send(d,"Recuérdame la prueba a las 14:00").text.contains("¿Para qué día?"),"hora sin fecha pide aclaración");
        check(send(d,"Hoy").text.contains("27 de diciembre de 2026 a las 14:00"),"fecha añade el dato sin cambiar hora inicial");
        send(d,"No");
        List<AgendaText.Entry> items=Arrays.asList(entry("Cita ficticia A",1),entry("Mi cita ficticia B",2),entry("Reunión para hablar de una cita",3),entry("Recordatorio",4),entry("Control médico ficticio",5),entry("Cita de mañana",26));
        for(String query:new String[]{"¿Qué citas tengo hoy?","¿Qué cita tengo hoy?","Muéstrame mis citas de hoy"}){
            Dialogue.Reply q=send(d,query);check(q.kind==AGENDA,"consulta detectada: "+query);
            String r=AgendaText.summary(items,q.text,NOW,CL);
            check(r.contains("Cita ficticia A")&&r.contains("Mi cita ficticia B"),"solo citas del día");
            check(!r.contains("Reunión")&&!r.contains("Recordatorio")&&!r.contains("Control")&&!r.contains("Cita de mañana"),"no mezcla categorías ni días");
        }
        System.out.println("Aprobadas "+n+" comprobaciones específicas del parche (JVM).");
    }
}
