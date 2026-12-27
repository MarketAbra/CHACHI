package app.chachi.companero;

public final class VoiceFlowTest {
    private static int n;
    private static void pass(boolean x){if(!x)throw new AssertionError("Prueba "+(n+1));n++;}
    public static void main(String[] args){
        pass(VoiceFlow.choose(true,true,true)==VoiceFlow.Engine.ANDROID);
        pass(VoiceFlow.choose(true,false,true)==VoiceFlow.Engine.VOSK);
        pass(VoiceFlow.choose(true,false,false)==VoiceFlow.Engine.NONE);
        pass(VoiceFlow.choose(false,true,true)==VoiceFlow.Engine.NONE);
        pass(VoiceFlow.choose(true,true,false)==VoiceFlow.Engine.ANDROID);
        var f=new VoiceFlow();pass(!f.acceptsAudio()&&!f.acceptsFinal());pass(f.mayFallback());pass(!f.beginCue());
        pass(f.prepared());pass(!f.afterCue());pass(f.beginCue());pass(!f.acceptsAudio());pass(!f.mayFallback());
        pass(!f.beginCue());pass(f.afterCue()&&f.acceptsAudio());f.stop(false);pass(!f.acceptsAudio()&&f.acceptsFinal());
        f.stop(true);pass(!f.acceptsFinal());
        f=new VoiceFlow();f.stop(true);pass(f.stopped()&&!f.prepared()&&!f.beginCue()&&!f.afterCue());
        f=new VoiceFlow();f.prepared();f.beginCue();f.stop(true);pass(!f.afterCue()&&!f.acceptsFinal());
        f=new VoiceFlow();f.stop(false);pass(!f.acceptsFinal()&&!f.mayFallback());
        System.out.println(n+" pruebas JVM del selector, compuerta de señal, parada y cancelación aprobadas.");
    }
}
