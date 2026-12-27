package app.chachi.companero;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

final class Local {
    static String words(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }
    static boolean agenda(String s) { return words(s).matches("(?s).*\\b(agenda|compromisos?|recordatorios?|recuerdame|mis citas|tengo (hoy|manana|esta semana)|agendar|anota(r)?|programa un aviso)\\b.*"); }
    static boolean lookup(String s) { return words(s).matches("(?s).*\\b(busca(r|me)?|busques|averigua(r|me)?|investiga(r|me)?|consulta en internet|pronostico|clima|temperatura|noticias|marcador|resultados?|cuando juega|como salio|partido|futbol|quien gano|cuanto cuesta|precio actual|ultima hora)\\b.*"); }
    private static final Pattern PRIVATE = Pattern.compile("(?iu)(@|https?://|www\\.|[0-9](?:[ .+()/-]*[0-9]){6,}|\\b(rut|dni|pasaporte|pin|clave|contrase[nñ]a|correo|domicilio|direcci[oó]n|tel[eé]fono|tarjeta|diagn[oó]stico|alergia|medicamento[s]?|receta m[eé]dica|mis contactos|se llama|me llamo|vivo en|mi padre se|mi pap[aá] se|mi niet[oae] se|mi nombre|n[uú]mero de cuenta|mi familia vive)\\b)");
    static boolean privateText(String s) { return PRIVATE.matcher(s).find(); }
    static boolean canSend(String s) { return s != null && !s.trim().isEmpty() && s.length() <= 480 && !privateText(s) && !agenda(s); }
    static boolean skipProvider(int code) { return code == 429 || code == 408 || code == 402 || code >= 500 && code <= 599; }
    static final String[] STORIES = {
        "El reloj del almacén. Cada tarde, don Emilio adelantaba cinco minutos el reloj del negocio para irse temprano. Una vecina lo descubrió y empezó a llegar cinco minutos antes para conversar. Al cabo de una semana, Emilio volvió a poner el reloj en hora. No quería perderse la charla.",
        "El árbol de la esquina. Clara plantó un limonero cuando la calle todavía era de tierra. Años después, un muchacho pidió un limón para su té. Clara le regaló tres y le explicó cómo plantar una semilla. Al año siguiente, alguien dejó un pequeño limonero en su puerta. No había firma, pero ella supo de quién era."
    };
    static final String[] JOKES = {"¿Qué hace una abeja en el gimnasio? ¡Zum-ba!", "Le dije a mi reloj que necesitaba tiempo. Me dio la hora.", "¿Por qué el libro de matemáticas estaba triste? Porque tenía muchos problemas."};
    static final String[] ANECDOTES = {"Una curiosidad: al principio, en Chile muchas radios se escuchaban en familia. A veces los vecinos se reunían alrededor de un solo aparato para seguir un partido. ¿Recuerdas cómo escuchabas los partidos antes?", "Un tema para conversar: hace años mucha gente reparaba zapatos, radios y relojes en su propio barrio. ¿Había algún oficio que te gustara ver de cerca?"};
}
