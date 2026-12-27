package app.chachi.companero;

/** Providers receive one approved public query, never a conversation history or app storage. */
interface ChatProvider {
    String label();
    String complete(String publicText,String key,OnlineCall call) throws Exception;
}
