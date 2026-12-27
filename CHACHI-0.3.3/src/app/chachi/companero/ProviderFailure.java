package app.chachi.companero;

import java.io.IOException;

final class ProviderFailure extends IOException {
    final boolean recoverable;
    ProviderFailure(String message,boolean recoverable){super(message);this.recoverable=recoverable;}
    static boolean recoverableStatus(int status){return status==408||status==429||status==404||status==410||(status>=500&&status<=599);}
}
