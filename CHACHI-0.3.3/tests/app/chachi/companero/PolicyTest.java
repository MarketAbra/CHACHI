package app.chachi.companero;

public final class PolicyTest {
    private static int count;
    private static void check(boolean v,String s){if(!v)throw new AssertionError(s);count++;}
    public static void main(String[] args){
        check(Local.lookup("¿Cuándo juega Chile?"),"búsqueda deportiva");
        check(Local.lookup("Dame el pronóstico para mañana"),"búsqueda clima");
        check(!Local.lookup("¿Por qué se oxida el hierro?"),"conversación general");
        check(Local.agenda("¿Qué compromisos tengo hoy?"),"agenda local");
        check(!Local.canSend("Anota mi cita privada"),"no enviar agenda");
        check(!Local.canSend("Me llamo Pedro"),"bloqueo obvio nombre");
        check(!Local.canSend("Mi teléfono es 12345678"),"bloqueo obvio teléfono");
        check(!Local.canSend("persona@dominio.cl"),"bloqueo obvio correo");
        check(Local.canSend("Debatamos el transporte público"),"texto general");
        for(int code:new int[]{429,402,408,500,503})check(Local.skipProvider(code),"respaldo: "+code);
        for(int code:new int[]{0,200,301,400,401,403,404})check(!Local.skipProvider(code),"no reenviar: "+code);
        System.out.println("Aprobadas "+count+" comprobaciones de reglas sin red.");
    }
}
