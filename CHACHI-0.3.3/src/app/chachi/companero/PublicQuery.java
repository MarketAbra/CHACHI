package app.chachi.companero;

import java.util.regex.Pattern;

/** Text gate, not a guarantee: a human still has to review the exact outgoing text. */
final class PublicQuery {
    static final int MAX=480;
    static final String INSTRUCTION="Eres CHACHI, un compañero conversacional amable para una persona mayor. Responde en español latinoamericano, con lenguaje claro, cálido y sencillo. No pidas datos personales. Si te piden un cuento, inventa uno breve y completo. Si te piden un dato que cambia (resultados, noticias, cotizaciones), di que esta conexión no consulta fuentes en vivo y no inventes. No afirmes que puedes ver ni cambiar la agenda, notas o dispositivo. No incluyas enlaces ni instrucciones para abrir otras apps. Mantén las respuestas breves.";
    private static final Pattern SENSITIVE=Pattern.compile("(?iu)\\b(?:agenda|citas?|recordatorios?|compras?|(?:guarda|crea|anota) (?:una |la |mi )?nota|notas? (?:personales|guardadas)|mis notas|mi nota|mi lista|mis listas|ag[eé]ndame|recu[eé]rdame|av[ií]same|mi domicilio|mi direcci[oó]n|mis datos|mi apellido|mi correo|mi tel[eé]fono|n[uú]mero de cuenta)\\b");
    private static final Pattern KEY=Pattern.compile("gsk_[A-Za-z0-9_-]{20,180}");
    static boolean validKey(String s){return s!=null&&KEY.matcher(s).matches();}
    static String reject(String raw){
        if(raw==null||raw.trim().isEmpty())return "Escribe o dicta una consulta.";
        String q=raw.trim();
        if(q.length()>MAX)return "La consulta es demasiado larga.";
        if(SENSITIVE.matcher(q).find()||Local.privateText(q)||Dialogue.privateIntent(q)||(q.contains("gsk_")||q.contains("sk-or-")))return "Esta consulta parece privada o de agenda. No se enviará. Usa CHACHI local para esos datos.";
        for(int i=0;i<q.length();i++){char c=q.charAt(i);int k=Character.getType(c);if((k==Character.CONTROL&&c!='\n'&&c!='\t')||k==Character.FORMAT)return "La consulta contiene caracteres invisibles. Revísala antes de enviar.";}
        return null;
    }
}
