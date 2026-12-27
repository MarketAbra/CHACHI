package app.chachi.companero;

/** Cannot open a connection or read storage. MainActivity executes typed local actions. */
final class ChachiController {
    enum Route { LOCAL, OFFER_PUBLIC_SEND, PRIVATE_UNAVAILABLE }
    static final class Decision {
        final Route route;
        final Dialogue.Reply reply;
        Decision(Route route,Dialogue.Reply reply){this.route=route;this.reply=reply;}
    }
    static Decision decide(Dialogue dialogue,String text,long time,boolean providerAvailable){
        Dialogue.Reply local=dialogue.accept(text,time,providerAvailable);
        if(local.kind!=Dialogue.Kind.CHAT&&local.kind!=Dialogue.Kind.SEARCH)return new Decision(Route.LOCAL,local);
        if(PublicQuery.reject(text)!=null)return new Decision(Route.PRIVATE_UNAVAILABLE,local);
        return new Decision(providerAvailable?Route.OFFER_PUBLIC_SEND:Route.LOCAL,local);
    }
}
