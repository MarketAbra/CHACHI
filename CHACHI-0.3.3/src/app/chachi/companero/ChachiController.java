package app.chachi.companero;

/** Cannot open a connection or read storage. MainActivity executes typed local actions. */
final class ChachiController {
    enum Route { LOCAL, OFFER_PUBLIC_SEND, PRIVATE_UNAVAILABLE }
    static final class Decision {
        final Route route;
        final Dialogue.Reply reply;
        Decision(Route route,Dialogue.Reply reply){this.route=route;this.reply=reply;}
    }
    private static final String NO_LIVE="No puedo comprobar información actual en esta versión. No voy a inventar un dato ni enviar la consulta.";
    private static boolean needsCurrentSource(String text){
        String n=Local.words(text);
        if(n.matches(".*\\b(?:cuento|relato|historia ficticia)\\b.*"))return false;
        return n.matches(".*\\b(?:pronostico|tiempo|clima|lluvia|llover|llovera|temperatura)\\b.*\\b(?:hoy|manana|ahora|esta semana)\\b.*")
            || n.matches(".*\\b(?:hoy|manana|ahora)\\b.*\\b(?:pronostico|clima|lluvia|llover|llovera|temperatura)\\b.*")
            || n.matches(".*\\b(?:resultados?|marcador|partidos?|jugo|juega|gano|perdio|empato)\\b.*(?:ultima vez|ultimo partido|anoche|hoy|ayer|colo[ -]colo).*" )
            || n.matches(".*\\b(?:colo[ -]colo)\\b.*\\b(?:resultados?|marcador|partido|jugo|juega|gano|perdio|empato)\\b.*")
            || n.matches(".*\\b(?:futbol|deportes)\\b.*\\b(?:hoy|ayer)\\b.*|.*\\b(?:hoy|ayer)\\b.*\\b(?:futbol|deportes)\\b.*")
            || n.matches(".*\\b(?:noticias de hoy|ultimas noticias|ultima hora|noticias recientes)\\b.*");
    }
    static Decision decide(Dialogue dialogue,String text,long time,boolean providerAvailable){
        Dialogue.Reply local=dialogue.accept(text,time,providerAvailable);
        if(local.kind!=Dialogue.Kind.CHAT&&local.kind!=Dialogue.Kind.SEARCH)return new Decision(Route.LOCAL,local);
        if(PublicQuery.reject(text)!=null)return new Decision(Route.PRIVATE_UNAVAILABLE,local);
        if(needsCurrentSource(text))return new Decision(Route.LOCAL,new Dialogue.Reply(Dialogue.Kind.SAY,NO_LIVE,0));
        return new Decision(providerAvailable?Route.OFFER_PUBLIC_SEND:Route.LOCAL,local);
    }
}
