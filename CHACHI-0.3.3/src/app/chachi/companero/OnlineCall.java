package app.chachi.companero;

import java.io.InterruptedIOException;
import javax.net.ssl.HttpsURLConnection;

final class OnlineCall {
    private volatile boolean cancelled;
    private HttpsURLConnection connection;
    synchronized void attach(HttpsURLConnection c) throws InterruptedIOException {check();connection=c;}
    boolean cancelled(){return cancelled;}
    void check() throws InterruptedIOException {if(cancelled||Thread.currentThread().isInterrupted())throw new InterruptedIOException("Solicitud cancelada");}
    void cancel(){cancelled=true;}
    synchronized void close(){if(connection!=null){connection.disconnect();connection=null;}}
}
