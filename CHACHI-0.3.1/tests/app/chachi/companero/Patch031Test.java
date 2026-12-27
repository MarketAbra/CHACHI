package app.chachi.companero;
import java.time.*;
import java.util.*;
import static app.chachi.companero.Dialogue.Kind.*;

public final class Patch031Test {
    static final ZoneId Z=ZoneId.of("America/Santiago");
    static final long NOW=ZonedDateTime.of(2026,12,27,14,0,0,0,Z).toInstant().toEpochMilli();
    static int n;
    static void yes(boolean p,String why){if(!p)throw new AssertionError(why);n++;}
    static Dialogue d(){return new Dialogue(Z);}
    static Dialogue.Reply t(Dialogue d,String s){return d.accept(s,NOW,false);}
    static AgendaText.Entry entry(String b,long time){return new AgendaText.Entry(){public String title(){return b;}public long time(){return time;}};}
    public static void main(String[] args){
        Dialogue d=d();yes(t(d,"Cuéntame un cuento").text.contains("reloj del almacén"),"el cuento llega al texto que se entrega a TTS");
        yes(t(d,"Hola, ¿cómo estás?").kind==SAY,"saludo compuesto");
        yes(t(d,"Agrega zanahorias a la lista de compras").text.contains("zanahorias"),"compra detectada");
        var a=t(d,"Sí");yes(a.kind==SAVE&&a.at==0&&a.text.equals("Compras: zanahorias"),"compra persistible sin fecha");
        yes(t(d,"Añade pan, leche y huevos").text.contains("pan, leche, huevos"),"adición corta");
        var b=t(d,"Sí");yes(b.kind==SAVE&&b.at==0,"sin fecha ni alarma");
        yes(t(d,"Crea una nota: control de inventario mañana a las 99:00").text.contains("¿La guardo?"),"la fecha es texto literal en nota");
        var c=t(d,"Sí");yes(c.kind==SAVE&&c.at==0&&c.text.endsWith("99:00"),"nota intacta");
        var entries=List.of(entry(a.text,a.at),entry(b.text,b.at),entry(c.text,c.at),entry("Cita inventario",NOW+60000));
        for(String q:new String[]{"Quiero la lista de compras","Quiero ver mi lista de compras"}){
            var r=t(d,q);yes(r.kind==AGENDA,"consulta local: "+q);String out=AgendaText.summary(entries,r.text,NOW,Z);
            yes(out.contains("zanahorias")&&out.contains("pan, leche, huevos")&&!out.contains("inventario"),"solo compras");
        }
        var noteQuery=t(d,"Muéstrame mis notas");yes(noteQuery.kind==AGENDA,"consulta notas local");
        String notes=AgendaText.summary(entries,noteQuery.text,NOW,Z);yes(notes.contains("99:00")&&!notes.contains("zanahorias")&&!notes.contains("Cita"),"solo notas");
        yes(t(d,"Agéndame una cita mañana a las 15:30").text.contains("28 de diciembre de 2026 a las 15:30"),"cita explícita");
        yes(t(d,"Cambia la hora a las dieciséis treinta").text.contains("28 de diciembre de 2026 a las 16:30"),"cambio explícito conserva día");
        var appointment=t(d,"Sí");yes(appointment.kind==SAVE&&appointment.text.toLowerCase().startsWith("cita"),"categoría de cita");
        yes(t(d,"Agéndame una hora para mañana a las 15:30").text.contains("28 de diciembre de 2026 a las 15:30"),"agéndame una hora");t(d,"No");
        yes(t(d,"Tengo una cita mañana a las tres y media").text.contains("mañana o en la tarde"),"hora hablada no inferida");
        yes(t(d,"En la tarde").text.contains("28 de diciembre de 2026 a las 15:30"),"aclaración AM/PM preserva mañana");t(d,"No");
        yes(t(d,"Tengo una cita el veintitrés de marzo de dos mil veintisiete a las quince treinta").text.contains("23 de marzo de 2027 a las 15:30"),"fecha completa hablada");
        yes(t(d,"Sí").text.equalsIgnoreCase("cita"),"la fecha no queda en el título");
        yes(t(d,"Tengo una cita el 20 de diciembre de 2026 a las 15:30").text.contains("otro año"),"fecha pasada pide año");
        yes(t(d,"Sí").kind!=SAVE,"sí no guarda en el pasado");
        yes(t(d,"En 2027").text.contains("¿A qué hora?"),"otro año conserva día/mes pero no hora obsoleta");
        yes(t(d,"A las tres y media de la tarde").text.contains("20 de diciembre de 2027 a las 15:30"),"corrección del año y nueva hora");
        yes(t(d,"No quiero guardarlo").text.contains("no guardé"),"negativa elimina borrador");yes(t(d,"Sí").kind!=SAVE,"sí no recupera");
        yes(t(d,"Tengo una cita ayer a las 16:00").text.contains("otro año"),"ayer no se interpreta como mañana");
        var newShop=t(d,"Agrega zanahorias a la lista de compras");yes(newShop.text.contains("zanahorias"),"compra nueva desde borrador vencido temporal");
        yes(t(d,"Sí").at==0,"compra sigue siendo no temporal");
        yes(!t(d,"Agrega un poco de alegría").text.contains("fecha"),"otro pedido no usa fechas");
        yes(t(d,"Tengo una cita hoy a las 13:00").text.contains("hora ya pasó"),"hora pasada del mismo día tiene mensaje distinto");t(d,"No");
        yes(t(d,"Tengo cita pasado mañana a las 16:00").text.contains("29 de diciembre"),"pasado mañana");
        yes(TtsPolicy.score(Locale.forLanguageTag("es-US"),false,false,true,300)>TtsPolicy.score(Locale.forLanguageTag("es-MX"),false,false,true,300),"preferencia es-US");
        yes(TtsPolicy.score(Locale.forLanguageTag("es-MX"),false,false,false,300)>=0,"voz local MX permitida");
        yes(TtsPolicy.score(Locale.forLanguageTag("es-419"),false,false,false,300)>=0,"latinoamérica admitida");
        yes(TtsPolicy.score(Locale.forLanguageTag("es-ES"),false,false,true,400)<0,"excluye español de España");
        yes(TtsPolicy.score(Locale.forLanguageTag("es-US"),true,false,true,400)<0,"voz de red rechazada");
        yes(TtsPolicy.score(Locale.forLanguageTag("es-US"),false,true,true,400)<0,"voz no instalada rechazada");
        System.out.println(n+" comprobaciones 0.3.1 aprobadas (intenciones, compras/notas, fechas y política de voz local).");
    }
}
