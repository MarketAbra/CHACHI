package app.chachi.companero;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.regex.*;

/** Local conversation and action preparation. Never calls the network or writes to disk. */
final class Dialogue {
    enum Kind { SAY, AGENDA, SAVE, OPEN, SEARCH, CHAT }
    static final class Reply {
        final Kind kind; final String text; final long at;
        Reply(Kind k,String t,long a){kind=k;text=t;at=a;}
    }
    private static final Locale ES=Locale.forLanguageTag("es-CL");
    private static final Pattern BUY=Pattern.compile("(?iu)^(?:voy a comprar|tengo que comprar|necesito comprar|lista de compras(?: de)?|compras(?=\\s*:)|comprar)\\s*[: ,]+(.+)$");
    private static final Pattern APPOINT=Pattern.compile("(?iu)^(?:(?:mañana|hoy|pasado mañana)\\s*[, ]+)?(?:tengo|tendré)\\s+(?:un[ao]?\\s+)?((?:control(?: médico)?|cita|consulta médica|dentista|hora al médico|examen|reunión|cumpleaños|onomástico|compromiso|entrevista|ceremonia|clase)\\b.*)$");
    private static final Pattern EVENT=Pattern.compile("(?iu)^(?:(?:mañana|hoy|pasado mañana)\\s+)?(?:(?:es|son)\\s+)?(?:(?:el|la|mi|un|una)\\s+)?((?:cumpleaños|onomástico|control médico|consulta médica|cita|reunión)\\b.+)$");
    private static final Pattern REMINDER=Pattern.compile("(?iu)\\b(recuérdame|recuerdame|avísame|avisame|pon (?:un |una )?(?:recordatorio|aviso))\\b");
    private static final Pattern EXPLICIT=Pattern.compile("(?iu)^(?:ag[eé]nda(?:r|me)?|programa(?:me)?|anota(?:r|me)?|crea|agrega|añade|anade)\\s+(?:(?:un|una|el|la|que)\\s+)?(.+)$");
    private static final Pattern NOTE=Pattern.compile("(?iu)^(?:anota|guarda|crea)(?:r)?\\s+(?:(?:una|la)\\s+)?nota\\s*[: ,]+(.+)$");
    private static final Pattern SHOP_ADD=Pattern.compile("(?iu)^(?:agrega(?:me)?|añade(?:me)?|anade(?:me)?|incorpora)(?:r)?\\s+(.+)$");
    private static final Pattern SHOP_SUFFIX=Pattern.compile("(?iu)\\s+(?:a|en) (?:la |mi )?lista(?: de compras)?$");
    private static final String MONTHS="enero|febrero|marzo|abril|mayo|junio|julio|agosto|septiembre|setiembre|octubre|noviembre|diciembre";
    private static final String DAY_NUMBER="(?:[0-9]{1,2}|[a-záéíóú]+(?: y [a-záéíóú]+)?)";
    private static final String YEAR_NUMBER="(?:[0-9]{4}|dos mil(?: [a-záéíóú]+(?: y [a-záéíóú]+)?)?)";
    private static final Pattern DATE_ES=Pattern.compile("(?iu)\\b("+DAY_NUMBER+") de ("+MONTHS+") (?:de|del) ("+YEAR_NUMBER+")\\b");
    private static final Pattern WEEKDAY=Pattern.compile("\\b(?:el |este )?(lunes|martes|miercoles|jueves|viernes|sabado|domingo)\\b");
    private static final Pattern CLOCK=Pattern.compile("^(?:(?:a las?|para las?)\\s+)?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|de la manana|de la tarde|de la noche|horas?)?$");
    private static final Pattern REL=Pattern.compile("\\b(?:dentro de|en) (media hora|una hora y media|(?:\\d{1,3}|un[ao]?|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|quince|veinte|treinta|cuarenta y cinco) (?:minutos?|horas?))$");
    private static final Pattern DATE_NUM=Pattern.compile("\\b(\\d{1,2}/\\d{1,2}/\\d{4})\\b");
    private static final Pattern DATE_WORD=Pattern.compile("\\b(pasado manana|manana|hoy|ayer)\\b");
    private static final Pattern CLOCK_TAIL=Pattern.compile("\\b(?:a las?|para las?)\\s+(.+)$");
    private static final Pattern TEMPORAL=Pattern.compile("\\b(?:lunes|martes|miercoles|jueves|viernes|sabado|domingo|semana|mes|ano|ayer|proxim[oa]|por la (?:manana|tarde|noche))\\b|\\d{1,2}[/.-]\\d{1,2}|\\b(?:el|este) \\d{1,2}\\b");
    private final ZoneId zone;
    private static final long TTL=5*60_000L;
    private String item="", topic="", greeting="", lastReply="";
    private boolean prepared, pendingNote;
    private LocalDate day, pastDay;
    private long when, since;
    private int heldHour=-1, heldMinute;
    private boolean heldAmbiguous;
    private int jokes, stories, anecdotes;
    Dialogue(ZoneId zone){this.zone=zone;}
    void clear(){drop();topic="";greeting="";lastReply="";}
    void drop(){item="";prepared=false;pendingNote=false;day=null;pastDay=null;when=0;since=0;heldHour=-1;heldMinute=0;heldAmbiguous=false;}
    private static String clean(String s){return s.trim().replaceAll("^[¡¿.,!?;: ]+|[¡¿.,!?;: ]+$", "").trim();}
    private static String key(String s){return clean(Local.words(s)).replaceAll("\\s+"," ");}
    static boolean echoes(String input,String output){
        String i=key(input), o=key(output);
        return !i.isEmpty()&&(o.equals(i)||o.startsWith("te escuche: «"+i+"»")||o.startsWith("te escuché: «"+i+"»"));
    }
    String format(long at){return Instant.ofEpochMilli(at).atZone(zone).format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' uuuu 'a las' HH:mm",ES));}
    private Reply say(String s){lastReply=s;return new Reply(Kind.SAY,s,0);}
    private Reply out(Kind k,String s){return new Reply(k,s,0);}
    private Reply prepare(long now){
        prepared=true;since=now;
        return say(when==0?(AgendaText.shoppingTitle(item)?"Voy a guardar en compras: «"+item.substring(item.indexOf(':')+1).trim()+"». ¿Lo guardo? Di sí o no.":"Voy a guardar esta nota: «"+item+"». ¿La guardo? Di sí o no."):"Voy a guardar «"+item+"» para el "+format(when)+". ¿Lo guardo? Di sí o no.");
    }
    private Reply missing(long now){
        prepared=false;since=now;
        if(heldAmbiguous)return say("¿Es en la mañana o en la tarde? También puedes decirme la hora en formato de 24 horas.");
        if(day==null)return say("¿Para qué día? Dime por ejemplo hoy, mañana o una fecha completa.");
        return say("¿A qué hora?");
    }
    private Reply prepareClock(CalendarTime tm,long now){
        if(tm.invalid)return noTime();
        if(tm.day!=null&&tm.day.isBefore(Instant.ofEpochMilli(now).atZone(zone).toLocalDate()))return past(tm.day,now);
        if(tm.day!=null)pastDay=null;
        if(tm.delay>0){day=null;pastDay=null;heldHour=-1;heldMinute=0;heldAmbiguous=false;when=now+tm.delay;return prepare(now);}
        if(tm.day!=null){
            // A requested change of date must not silently inherit an old time.
            if(day!=null&&!tm.hasTime){heldHour=-1;heldMinute=0;heldAmbiguous=false;}
            day=tm.day;
        }
        if(tm.hasTime){heldHour=tm.hour;heldMinute=tm.minute;heldAmbiguous=tm.ambiguous;}
        return finishClock(now);
    }
    private Reply finishClock(long now){
        when=0;
        if(heldHour<0||heldAmbiguous||day==null)return missing(now);
        LocalDateTime local=day.atTime(heldHour,heldMinute);java.util.List<ZoneOffset> offsets=zone.getRules().getValidOffsets(local);
        when=offsets.size()==1?local.toInstant(offsets.get(0)).toEpochMilli():0;
        if(offsets.size()!=1)return noTime();
        if(when<=now){prepared=false;when=0;heldHour=-1;heldMinute=0;heldAmbiguous=false;since=now;return say("Esa hora ya pasó. No guardé nada. Dime una hora futura o un día distinto.");}
        return prepare(now);
    }
    private Reply noTime(){prepared=false;day=null;pastDay=null;heldHour=-1;heldMinute=0;heldAmbiguous=false;when=0;return say("No pude interpretar esa fecha u hora con seguridad. No he guardado nada. Dime hoy o mañana y una hora, por ejemplo: «mañana a las 15:30».");}
    private Reply past(LocalDate old,long now){
        prepared=false;pastDay=old;day=null;heldHour=-1;heldMinute=0;heldAmbiguous=false;when=0;since=now;
        return say("Esa fecha ya pasó. ¿Quisiste decir otro año? Dime el año correcto o una fecha futura. Todavía no guardé nada.");
    }
    private static boolean yes(String n){return n.matches("(?:si(?:,? (?:por favor|guardal[oa]|confirmo))?|confirmo|guardal[oa](?:,? por favor)?)");}
    private static boolean no(String n){
        return n.matches(".*\\bno\\b.*|.*\\b(?:cancel[ae](?:r|lo|la)?|descart[ae](?:r|lo|la)?|olvidal[oa]|olvida (?:esto|eso|el borrador)|dejalo(?: asi)?|borra (?:esto|eso|el borrador)|prefiero (?:cancelar|pasar)|mejor (?:dejalo|otro dia)|nope)\\b.*");
    }
    private static boolean correction(String n){return n.matches("(?:mejor|en realidad|corrijo|correccion|cambia(?:lo|la)?|quise decir|espera|perdon|era|es|seria)\\b.*");}
    static String offline(Kind kind){
        return kind==Kind.SEARCH?"No puedo comprobar eso: esta versión solo funciona en el teléfono. Prefiero no inventarlo.":"No tengo una respuesta para eso. En esta versión las consultas por internet están desactivadas.";
    }
    private static boolean question(String n){return n.matches("^(?:que|cual(?:es)?|cuando|donde|quien(?:es)?|como|cuant[oa]s?|por que|es cierto|hay|sabes|puedes averiguar)\\b.*");}
    private static boolean agendaQuery(String n){return n.matches("(?:que tengo pendiente(?:s)?|que pendientes tengo|mis pendientes)(?: por favor)?") || n.matches(".*\\b(?:que (?:tengo|hay|anote|.* (?:tengo|hay|anote))|cuales son|cuando (?:tengo|es)|a que hora (?:tengo|es)|leeme|muestrame|dime|revisa|consulta|ver|mostrar)\\b.*") && n.matches(".*\\b(?:agenda|compromisos?|citas?|control(?:es)?|recordatorios?|reuniones|reunion|notas?|compras|cumpleanos|onomasticos?)\\b.*") || n.matches("(?:que tengo|que hay|que me toca) (?:para )?(?:hoy|manana|pasado manana|esta semana)");}
    private static boolean unsafePersonal(String n){return n.matches(".*\\b(?:mi (?:control|cita|agenda|lista|compra|reunion|cumpleanos|onomastico|telefono|enfermedad)|mis (?:notas|compras|controles|recordatorios|citas|reuniones|compromisos|medicamentos)|control medico|consulta medica|tengo que comprar|voy a comprar)\\b.*");}
    // Addressing CHACHI after tapping the mic is not voice activation.
    private static String withoutVocative(String text){return clean(clean(text).replaceFirst("(?iu)^chachi(?:\\s*[,;:!?¿¡]+\\s*|\\s+)",""));}
    static boolean privateIntent(String raw){
        raw=withoutVocative(raw);String n=key(raw);
        return Local.agenda(n)||unsafePersonal(n)||BUY.matcher(raw).matches()||APPOINT.matcher(raw).matches()||EVENT.matcher(raw).matches()||REMINDER.matcher(raw).find()||NOTE.matcher(raw).matches()||EXPLICIT.matcher(raw).matches()||agendaQuery(n)||localQuery(n)||memoQuery(n)||!shopping(raw).isEmpty();
    }
    Reply accept(String raw,long now,boolean remotePossible){
        String s=withoutVocative(raw),n=key(s);
        if(n.isEmpty())return say("No entendí el mensaje. ¿Lo puedes intentar otra vez?");
        if(!item.isEmpty() && (now<since || now-since>TTL))drop();
        String products=shopping(s);Matcher note=NOTE.matcher(s);boolean makeNote=note.matches();
        if(!item.isEmpty()){
            if(no(n)){drop();return say("De acuerdo, no guardé nada.");}
            if(yes(n)){
                if(!prepared)return pastDay!=null?say("Esa fecha ya pasó. Dime el año correcto o una fecha futura."):say("Todavía me falta la fecha o la hora. ¿Cuándo es?");
                if(when!=0 && when<=now){if(day!=null&&day.isBefore(Instant.ofEpochMilli(now).atZone(zone).toLocalDate()))return past(day,now);prepared=false;heldHour=-1;when=0;since=now;return say("Esa hora ya pasó. No lo guardé. Dime una hora nueva.");}
                Reply r=new Reply(Kind.SAVE,item,when);drop();return r;
            }
            if(makeNote||!products.isEmpty()||localQuery(n)||agendaQuery(n)||memoQuery(n)){
                drop();
                if(makeNote)return begin(clean(note.group(1)),null,now,true);
                if(!products.isEmpty())return begin("Compras: "+products,null,now,true);
                return out(Kind.AGENDA,n);
            }
            if(pendingNote){
                drop();return say("Descarté el borrador anterior. No guardé nada. Si quieres, vuelve a pedírmelo desde el principio.");
            }
            if(heldAmbiguous && n.matches("(?:de|en|por|a) la (?:manana|tarde|noche)|(?:am|pm)")){
                boolean pm=n.endsWith("tarde")||n.endsWith("noche")||n.equals("pm");
                heldHour=heldHour%12+(pm?12:0);
                if(n.endsWith("noche")&&heldHour==12)heldHour=0;
                heldAmbiguous=false;
                return finishClock(now); // A period of day is not a new calendar date.
            }
            // Only dedicated time/date replies can amend an existing draft. Another
            // request or conversational reply cannot silently keep it confirmable.
            String edit=n.replaceFirst("^(?:(?:mejor|en realidad|corrijo|correccion|cambia(?:lo|la)?|quise decir|perdon)[ ,]+)+(?:(?:la hora |la fecha )?(?:que sea |para )?)?", "");
            if(pastDay!=null){
                Matcher y=Pattern.compile("^(?:en |para |el ano |ano )?("+YEAR_NUMBER+")$").matcher(edit);
                if(y.matches())try{
                    LocalDate old=pastDay, revised=LocalDate.of(yearNumber(y.group(1)),old.getMonth(),old.getDayOfMonth());
                    if(revised.isBefore(Instant.ofEpochMilli(now).atZone(zone).toLocalDate()))return past(revised,now);
                    pastDay=null;day=revised;return missing(now);
                }catch(DateTimeException e){return say("Ese día no existe en ese año. Dime una fecha completa futura.");}
            }
            CalendarTime tm=new CalendarTime(edit,now,zone);
            boolean temporalReply=edit.matches("^(?:(?:para |el |este )?(?:hoy|manana|pasado manana|ayer|lunes|martes|miercoles|jueves|viernes|sabado|domingo|\\d{1,2}/).*|(?:a las?|para las?|en|dentro de)\\s+.+|(?:\\d{1,2}(?::\\d{2})?|mediodia|medianoche)(?:\\s+(?:am|pm|horas?|(?:de|en|por|a) la (?:manana|tarde|noche)))?)$")||DATE_ES.matcher(edit).find();
            if((temporalReply||tm.hasTime&&!tm.invalid&&CLOCK.matcher(clockWords(edit)).matches())&&(tm.hasTime||tm.day!=null||tm.invalid))return prepareClock(tm,now);
            if(pastDay!=null)return say("Esa fecha ya pasó. Dime el año correcto o una fecha futura. No guardé nada.");
            if(correction(n)){drop();return say("Descarté el borrador anterior: el cambio no indicaba un día u hora concretos. No guardé nada.");}
            drop();return say("Descarté el borrador porque no entendí el cambio. No guardé nada. Si quieres, vuelve a pedírmelo.");
        }
        if(!topic.equals("día")&&(yes(n)||n.matches("(?:no|cancela|cancelalo|mejor no|no quiero|olvidalo|descartalo)")))return say("No hay nada pendiente por guardar.");
        if(n.matches("(?:abre|abrir|muestra) (?:la )?agenda(?: y notas)?|agenda y notas"))return out(Kind.OPEN,"");
        if(n.matches("(?:que (?:dia|fecha|hora) (?:es|tenemos|estamos)(?: hoy| ahora)?|(?:la )?(?:fecha|hora) de hoy|dime (?:la fecha|la hora|el dia)|en que dia estamos)"))return say("Hoy es "+format(now)+".");
        if(localQuery(n)||agendaQuery(n)||memoQuery(n))return out(Kind.AGENDA,n);
        if(makeNote)return begin(clean(note.group(1)),null,now,true);
        if(!products.isEmpty())return begin("Compras: "+products,null,now,true);
        // Remove the scheduling suffix without normalizing the original product names.
        Matcher reminder=REMINDER.matcher(s);
        boolean rem=reminder.find();
        String before=rem?clean(s.substring(0,reminder.start())):s;
        String after=rem?clean(s.substring(reminder.end())):"";
        if(rem&&before.isEmpty())before=after.replaceFirst("(?iu)^(?:de|que|para)\\s+", "");
        String title=stripTime(before);
        Matcher buy=BUY.matcher(title), app=APPOINT.matcher(title), event=EVENT.matcher(title), explicit=EXPLICIT.matcher(title);
        boolean shopReminder=rem&&buy.matches(), appFound=app.matches(), eventFound=event.matches();
        boolean command=explicit.matches()&&(n.matches("^(?:agendame|agenda|agendar|programa|programame)\\b.*")||key(explicit.group(1)).matches("^(?:cita|hora|recordatorio|control|reunion|compromiso|aviso)\\b.*"));
        if(shopReminder||appFound||eventFound||command||rem&&!question(n)){
        CalendarTime tm=new CalendarTime(n,now,zone);
        if(shopReminder)return begin("Compras: "+productList(buy.group(1)),tm,now,false);
        if(appFound)return begin(clean(app.group(1)),tm,now,false);
        if(eventFound&&(tm.requested||rem))return begin(clean(event.group(1).replaceFirst("(?iu)\\s+es$", "")),tm,now,false);
        if(command&&!question(n)){String name=clean(explicit.group(1)).replaceFirst("(?iu)\\s+para$", "");
            if(key(name).equals("hora"))name="Cita";
            return begin(name,tm,now,false);}
        if(rem&&!question(n))return begin(title,tm,now,false);
        }
        if(n.matches("(?:hola(?:[, ]+chachi)?(?:[, ]+¿?como estas)?|buenos dias|buenas tardes|buenas noches|que tal|como estas)")){
            topic="saludo";String line=n.equals("buenos dias")?"¡Buenos días! ¿Cómo amaneciste?":n.equals("buenas tardes")?"¡Buenas tardes! ¿Cómo va tu día?":n.equals("buenas noches")?"¡Buenas noches! ¿Cómo estuvo tu día?":"¡Hola! ¿Cómo estás?";
            if(line.equals(greeting))line="Qué gusto saludarte. ¿Cómo te ha ido?";greeting=line;return say(line);
        }
        if(remotePossible && n.matches(".*\\b(?:cuento|historia|relato)\\b.*\\b(?:sobre|acerca de|de|con)\\s+.+") && n.matches("^(?:cuentame|cuenta|inventame|inventa|dime|quiero|me cuentas)\\b.*"))return out(Kind.CHAT,s);
        if(n.matches("(?:cuentame|cuenta(?:me)?|dime|quiero (?:oir|escuchar)|me cuentas|otro|otra|un|una|por favor)\\b.*\\b(?:cuentos?|historias?)\\b.*|(?:otro cuento|otra historia)")){topic="cuento";return say(Local.STORIES[stories++%Local.STORIES.length]);}
        if(n.matches("(?:cuentame|cuenta(?:me)?|dime|quiero (?:oir|escuchar)|me cuentas|otro|un|por favor)\\b.*\\b(?:chistes?|broma)\\b.*")){topic="chiste";return say(Local.JOKES[jokes++%Local.JOKES.length]);}
        if(n.matches("(?:cuentame|dime|otra|una|me cuentas)\\b.*\\b(?:anecdotas?|curiosidades)\\b.*")){topic="anécdota";return say(Local.ANECDOTES[anecdotes++%Local.ANECDOTES.length]);}
        if(n.matches("(?:otro|otra|uno mas|una mas)(?:,? por favor)?")){
            if(topic.equals("cuento"))return say(Local.STORIES[stories++%Local.STORIES.length]);
            if(topic.equals("chiste"))return say(Local.JOKES[jokes++%Local.JOKES.length]);
            if(topic.equals("anécdota"))return say(Local.ANECDOTES[anecdotes++%Local.ANECDOTES.length]);
        }
        if(n.matches("(?:es (?:un )?(?:bonito|lindo|hermoso) dia|que (?:bonito|lindo|hermoso) dia|hace (?:un )?(?:bonito|lindo) dia|hoy esta lindo el dia)")){
            topic="día";String line="¡Qué bueno! Da gusto cuando amanece un día así. ¿Has salido a disfrutarlo?";return say(line.equals(lastReply)?"Estos días dan ganas de salir un ratito. ¿Qué te gusta hacer cuando está así?":line);
        }
        if(topic.equals("día")&&(yes(n)||n.matches("si[, ].*|sali\\b.*|fui a (?:caminar|pasear).*"))){topic="";return say("Qué bien. A veces un paseo corto basta para despejarse. ¿Qué fue lo que más disfrutaste?");}
        if(topic.equals("día")&&n.matches("no\\b.*|todavia no.*")){topic="";return say("También se puede disfrutar desde la casa. A mí me gusta la idea de sentarse un ratito junto a la ventana.");}
        if(n.matches("(?:estoy |muy |me siento )?bien(?:[, ]+(?:gracias|y tu))*")){topic="saludo";return say("Me alegra. ¿Cómo ha estado tu día?");}
        if(n.matches("(?:estoy|me siento) (?:triste|solo|sola|cansado|cansada|preocupado|preocupada)(?:\\b.*)?")){topic="";return say("Siento que estés pasando por eso. Si quieres, cuéntame qué te tiene así.");}
        if(n.matches("(?:muchas |muchisimas )?gracias(?:[, ]+chachi)?"))return say("De nada. Me alegra acompañarte.");
        if(privateIntent(s)||Local.privateText(s))return say("No envié ese mensaje. Si quieres consultar tu agenda, dime por ejemplo «¿qué compromisos tengo hoy?».");
        if((Local.lookup(n)&&(question(n)||n.matches("(?:busca|averigua|investiga|consulta|noticias|pronostico|clima|temperatura|resultados?|marcador|precio actual|ultima hora)\\b.*")))||question(n)&&!n.matches("como (?:estas|te llamas).*|que (?:piensas|opinas|te gusta).*"))return out(Kind.SEARCH,s);
        if(remotePossible)return out(Kind.CHAT,s);
        if(n.matches(".*\\b(hablemos|conversemos|me gusta|me gustan|me acuerdo|recuerdo)\\b.*")&&!s.contains("?")&&!s.contains("¿"))return say("Cuéntame un poco más. ¿Qué es lo que más te gusta de eso?");
        return out(Kind.CHAT,s);
    }
    private Reply begin(String title,CalendarTime tm,long now,boolean note){
        if(title.isEmpty()||key(title).matches("(?:en|dentro de|a las?|para las?|pasado manana|manana|hoy)\\b.*")||title.matches("(?iu)(una? |el |la )?(?:recordatorio|aviso)"))return say("No he guardado nada. Dime qué quieres anotar y para cuándo.");
        if(title.length()>240)return say("No guardé nada: el texto es muy largo. Dímelo en menos palabras.");
        item=title;since=now;
        if(note){pendingNote=true;when=0;return prepare(now);}
        if(tm.invalid)return noTime();
        if(tm.day!=null&&tm.day.isBefore(Instant.ofEpochMilli(now).atZone(zone).toLocalDate()))return past(tm.day,now);
        day=tm.day;
        if(!tm.hasTime)return say(key(title).startsWith("control")?"¿A qué hora tienes el control?":"¿Para qué día y a qué hora quieres agendarlo?");
        return prepareClock(tm,now);
    }
    private static String stripTime(String raw){
        raw=DATE_ES.matcher(raw).replaceAll(" " );
        return clean(raw.replaceFirst("(?iu)^(?:pasado mañana|mañana|hoy)\\s*[, ]+", "")
            .replaceFirst("(?iu)\\s+(?:dentro de|en) (?:media hora|una hora y media|[0-9]+ (?:horas?|minutos?)|(?:un[ao]?|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez|quince|veinte|treinta|cuarenta y cinco) (?:horas?|minutos?))\\s*$", "")
            .replaceFirst("(?iu)\\s+(?:a las?|para las?)\\s+.*$", "")
            .replaceFirst("(?iu)\\s+(?:para )?(?:pasado mañana|mañana|hoy|ayer|(?:el |este )?(?:lunes|martes|miércoles|jueves|viernes|sábado|domingo)|(?:el )?\\d{1,2}/\\d{1,2}/\\d{4})$", "").replaceFirst("(?iu)\\s+(?:el|para)\\s*$", ""));
    }
    static boolean memoQuery(String n){return n.matches("^(?:(?:que (?:anote|guarde|te conte|te dije)|(?:busca|revisa) en mis notas)(?: (?:sobre|de) .+)?|(?:que sabes|que recuerdas) de mi|mis recuerdos)$");}
    private static boolean localQuery(String n){
        return n.matches("^(?:(?:quiero(?: ver| revisar| escuchar| consultar)?|dame|dime|muestrame|ensename|leeme|ver|consulta|revisa) )?(?:la |mi |mis |las )?(?:lista de compras|compras|notas|agenda)(?: por favor)?$");
    }
    private static String productList(String s){return clean(s).replaceAll("(?iu)\\s*[,;]\\s*",", ").replaceFirst("(?iu)\\s+y\\s+(?=[^,;]+$)",", ");}
    private static String shopping(String s){
        if(REMINDER.matcher(s).find())return "";
        Matcher add=SHOP_ADD.matcher(s);
        if(add.matches()){
            String raw=add.group(1);Matcher suffix=SHOP_SUFFIX.matcher(raw);
            if(suffix.find())return productList(raw.substring(0,suffix.start()));
            if(key(s).matches("^anade(?:me)?\\b.*")&&!key(raw).matches("^(?:(?:un|una|la|el) )?(?:cita|nota|control|reunion|recordatorio|aviso|agenda)\\b.*"))return productList(raw);
        }
        Matcher buy=BUY.matcher(s);return buy.matches()?productList(buy.group(1)):"";
    }
    private static int smallNumber(String word){
        if(word.matches("[0-9]{1,2}"))return Integer.parseInt(word);
        String[] names={"cero","uno","dos","tres","cuatro","cinco","seis","siete","ocho","nueve","diez","once","doce","trece","catorce","quince","dieciseis","diecisiete","dieciocho","diecinueve","veinte","veintiuno","veintidos","veintitres","veinticuatro","veinticinco","veintiseis","veintisiete","veintiocho","veintinueve"};
        if(word.equals("primer")||word.equals("primero")||word.equals("un")||word.equals("una"))return 1;
        for(int i=0;i<names.length;i++)if(names[i].equals(word))return i;
        String[] tens={"treinta","cuarenta","cincuenta","sesenta","setenta","ochenta","noventa"};
        String[] parts=word.split(" y ",-1);
        for(int i=0;i<tens.length;i++)if(parts[0].equals(tens[i])){
            if(parts.length==1)return 30+10*i;
            if(parts.length==2){int u=smallNumber(parts[1]);if(u>0&&u<10)return 30+10*i+u;}
        }
        return -1;
    }
    private static int yearNumber(String s){
        if(s.matches("[0-9]{4}"))return Integer.parseInt(s);
        if(s.equals("dos mil"))return 2000;
        if(s.startsWith("dos mil ")){int tail=smallNumber(s.substring(8));if(tail>=0)return 2000+tail;}
        return 0;
    }
    private static String canonicalDates(String s){
        Matcher m=DATE_ES.matcher(s);StringBuffer out=new StringBuffer();
        while(m.find()){
            int month=java.util.List.of("enero","febrero","marzo","abril","mayo","junio","julio","agosto","septiembre","octubre","noviembre","diciembre").indexOf(m.group(2).replace("setiembre","septiembre"))+1;
            int d=smallNumber(m.group(1)),y=yearNumber(m.group(3));
            m.appendReplacement(out,y>0&&d>0?d+"/"+month+"/"+y:"00/00/0000");
        }
        return m.appendTail(out).toString();
    }
    private static String clockWords(String s){
        Matcher spoken=Pattern.compile("^([a-z]+|\\d{1,2}) (?:y )?([a-z]+(?: y [a-z]+)?|\\d{1,2})(\\s+(?:am|pm|de la (?:manana|tarde|noche)))?$").matcher(s);
        if(spoken.matches()){
            int h=smallNumber(spoken.group(1)),m=smallNumber(spoken.group(2));
            if(h>=0&&h<=23&&m>=0&&m<=59)return h+":"+(m<10?"0":"")+m+(spoken.group(3)==null?"":spoken.group(3));
        }

        String[] words={"cero","una","dos","tres","cuatro","cinco","seis","siete","ocho","nueve","diez","once","doce","trece","catorce","quince","dieciseis","diecisiete","dieciocho","diecinueve","veinte","veintiuna","veintidos","veintitres"};
        for(int i=0;i<words.length;i++)s=s.replaceFirst("^"+words[i]+"\\b",Integer.toString(i));
        return s.replaceFirst("^un[oa]?\\b","1").replaceFirst(" y (?:media|treinta)\\b",":30").replaceFirst(" y cuarto\\b",":15").replaceFirst(" y cuarenta y cinco\\b",":45").replaceFirst("^mediodia$","12:00").replaceFirst("^medianoche$","00:00").replaceAll("([ap])\\.\\s*m\\.?","$1m");
    }
    private static final class CalendarTime {
        final ZoneId zone;final long now;final LocalDate today;LocalDate day;
        boolean hasTime, invalid,requested,ambiguous;int hour, minute;long delay;
        CalendarTime(String n,long ms,ZoneId z){
            n=canonicalDates(n);
            zone=z;now=ms;today=Instant.ofEpochMilli(ms).atZone(z).toLocalDate();
            Matcher rel=REL.matcher(n), num=DATE_NUM.matcher(n);
            if(num.find()){
                try{day=LocalDate.parse(num.group(1),DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT));}catch(DateTimeException e){invalid=true;}
                if(num.find())invalid=true;
            }
            String clear=n.replaceAll("\\b(?:de|en|por|a) la (?:manana|tarde|noche)\\b", "");
            Matcher d=DATE_WORD.matcher(clear);if(d.find()){
                if(day!=null)invalid=true;
                day=today.plusDays(d.group().equals("pasado manana")?2:d.group().equals("manana")?1:d.group().equals("ayer")?-1:0);
                if(d.find())invalid=true;
            }
            Matcher weekday=WEEKDAY.matcher(clear);if(weekday.find()){
                if(day!=null)invalid=true;
                int w=java.util.List.of("lunes","martes","miercoles","jueves","viernes","sabado","domingo").indexOf(weekday.group(1))+1;
                day=today.with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.of(w)));
                if(weekday.find())invalid=true;
            }
            if(n.matches(".*\\b(?:o|u)\\s+(?:hoy|manana|pasado manana|a las?|para las?|en|dentro de|\\d{1,2}(?::\\d{2}|/))\\b.*"))invalid=true;
            requested=day!=null||invalid;
            if(!rel.find(0)&&n.matches(".*\\b(?:dentro de|en) (?:[0-9]+|[a-z]+(?: y [a-z]+)?) (?:minutos?|horas?|dias?|semanas?)\\b.*")){invalid=true;requested=true;}
            if(rel.find(0)){
                requested=true;String r=rel.group(1);int m=r.equals("media hora")?30:r.equals("una hora y media")?90:0;
                if(m==0){int ix=r.lastIndexOf(' ');String qty=r.substring(0,ix);int q;
                    try{q=Integer.parseInt(qty);}catch(NumberFormatException e){switch(qty){case "dos":q=2;break;case "tres":q=3;break;case "cuatro":q=4;break;case "cinco":q=5;break;case "seis":q=6;break;case "siete":q=7;break;case "ocho":q=8;break;case "nueve":q=9;break;case "diez":q=10;break;case "quince":q=15;break;case "veinte":q=20;break;case "treinta":q=30;break;case "cuarenta y cinco":q=45;break;default:q=1;}}
                    m=r.endsWith("hora")||r.endsWith("horas")?q*60:q;
                }
                if(m==0||day!=null||TEMPORAL.matcher(clear).find()||CLOCK_TAIL.matcher(n).find())invalid=true;else{delay=m*60_000L;hasTime=true;}return;
            }
            n=n.replaceAll("\\b(?:en|por|a) la (manana|tarde|noche)\\b","de la $1");
            Matcher tail=CLOCK_TAIL.matcher(n);boolean explicitClock=tail.find();String clock=explicitClock?tail.group(1):n;
            clock=clock.replaceFirst("\\s+(?:para )?(?:el |este )?(?:lunes|martes|miercoles|jueves|viernes|sabado|domingo)$", "");
            clock=clock.replaceFirst("^(?:hoy|pasado manana|manana)\\s+", "").replaceFirst("(?<!de la)\\s+(?:pasado manana|manana|hoy|ayer|(?:el )?\\d{1,2}/\\d{1,2}/\\d{4})$", "");
            Matcher c=CLOCK.matcher(clockWords(clock));
            if(c.matches()){
                hour=Integer.parseInt(c.group(1));minute=c.group(2)==null?0:Integer.parseInt(c.group(2));String tag=c.group(3);
                if(tag!=null&&!tag.startsWith("hora")){
                    if(hour<1||hour>12)invalid=true;
                    else if(tag.endsWith("noche") && hour==12)hour=0;
                    else if(tag.equals("pm")||tag.endsWith("tarde")||tag.endsWith("noche"))hour=hour==12?12:hour+12;
                    else if(hour==12)hour=0;
                }
                hasTime=!invalid&&hour<24&&minute<60;invalid|=!hasTime;requested=true;
                ambiguous=hasTime && tag==null && hour>=1 && hour<=12 && !clock.equals("mediodia") && !clock.equals("medianoche");
            }else if(explicitClock){invalid=true;requested=true;}
            String dateCheck=WEEKDAY.matcher(DATE_WORD.matcher(DATE_NUM.matcher(clear).replaceAll("")).replaceAll("")).replaceAll("");
            if(TEMPORAL.matcher(dateCheck).find()){invalid=true;requested=true;}
        }
    }
}
