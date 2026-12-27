package app.chachi.companero;

/** Per-attempt gate. The platform adapters cannot feed audio before the cue and its tail. */
final class VoiceFlow {
    enum Engine {ANDROID, VOSK, NONE}
    static Engine choose(boolean offline,boolean androidReady,boolean voskPossible){
        return !offline?Engine.NONE:androidReady?Engine.ANDROID:voskPossible?Engine.VOSK:Engine.NONE;
    }
    private boolean prepared,cue,acceptAudio,stopped,cancelled;
    synchronized boolean prepared(){if(stopped||cue)return false;prepared=true;return true;}
    synchronized boolean beginCue(){if(stopped||!prepared||cue)return false;cue=true;return true;}
    synchronized boolean afterCue(){if(stopped||!cue)return false;acceptAudio=true;return true;}
    synchronized boolean acceptsAudio(){return acceptAudio&&!stopped;}
    synchronized boolean acceptsFinal(){return acceptAudio&&!cancelled;}
    synchronized boolean mayFallback(){return !cue&&!stopped;}
    synchronized boolean stopped(){return stopped;}
    synchronized void stop(boolean discard){stopped=true;cancelled|=discard;}
}
