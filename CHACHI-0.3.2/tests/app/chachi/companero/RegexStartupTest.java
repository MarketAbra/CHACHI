package app.chachi.companero;

import java.lang.reflect.Field;
import java.time.ZoneId;
import java.util.regex.Pattern;

/** Loads Dialogue and exports the actual static expressions for the host ICU check. */
public final class RegexStartupTest {
    private static Pattern get(String name) throws Exception {
        Field f=Dialogue.class.getDeclaredField(name);
        f.setAccessible(true);
        return (Pattern)f.get(null);
    }
    private static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    public static void main(String[] args) throws Exception {
        Dialogue dialogue=new Dialogue(ZoneId.of("America/Santiago"));
        if(args.length==1&&args[0].equals("--patterns")){
            for(Field f:Dialogue.class.getDeclaredFields())if(f.getType()==Pattern.class){
                Pattern p=get(f.getName());check((p.flags()&Pattern.UNICODE_CHARACTER_CLASS)==0,f.getName());
                System.out.println(f.getName()+"\t"+p.pattern());
            }
            return;
        }
        check(dialogue.accept("Hola",0,false).kind==Dialogue.Kind.SAY,"Dialogue inicia y responde");
        Pattern a=get("APPOINT"), e=get("EVENT");
        check(a.matcher("MAÑANA TENDRÉ UNA REUNIÓN").matches(),"cita con forma acentuada");
        check(e.matcher("Mañana es el ONOMÁSTICO de Paz").matches(),"evento con forma acentuada");
        check(!a.matcher("Tengo una reunióncita").matches(),"respeta límite de palabra en cita");
        check(!e.matcher("Mañana es el cumpleañosfalso").matches(),"respeta límite de palabra en evento");
        System.out.println("Aprobadas 5 comprobaciones de arranque y expresiones en JVM.");
    }
}
