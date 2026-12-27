package app.chachi.companero;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Handler;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Android TTS only; latest reply stays in RAM until spoken, cancelled or reported unavailable. */
final class LocalTts {
    private final Context context;
    private final Handler main;
    private final BooleanSupplier isolated;
    private final ArrayDeque<String> candidates=new ArrayDeque<>();
    private TextToSpeech tts;
    private List<Voice> voices=Collections.emptyList();
    private boolean loading=true, disposed;
    private int generation, serial;
    private Reply pending, active;
    private String token;
    private Runnable timer;
    private static final String UNAVAILABLE="No hay una voz local en español latino disponible. Puedes seguir leyendo las respuestas.";
    private static final String FAILED="No pude leer esta respuesta en voz alta. El texto sigue en pantalla.";
    private static final String OFFLINE="Para oír la respuesta, activa el modo avión y apaga el Wi-Fi. Puedes seguir leyendo.";
    private static final class Reply {
        final String text;
        final Consumer<String> status;
        int nextVoice; boolean started;
        Reply(String t,Consumer<String> s){text=t;status=s;}
    }
    LocalTts(Context c,Handler h,BooleanSupplier isolated){context=c;main=h;this.isolated=isolated;open(null);}
    private void open(String engine){
        if(disposed)return;
        if(tts!=null)try{tts.shutdown();}catch(RuntimeException ignored){}
        loading=true;int stamp=++generation;tts=null;
        try{
            TextToSpeech.OnInitListener init=outcome->main.post(()->ready(stamp,outcome));
            tts=engine==null?new TextToSpeech(context,init):new TextToSpeech(context,init,engine);
            if(engine==null){String def=tts.getDefaultEngine();List<TextToSpeech.EngineInfo> engines=tts.getEngines();
                if(engines!=null)for(TextToSpeech.EngineInfo e:engines)if(e.name!=null&&!e.name.equals(def)&&!candidates.contains(e.name))candidates.addLast(e.name);}
        }catch(RuntimeException ignored){main.post(()->ready(stamp,TextToSpeech.ERROR));}
        main.postDelayed(()->{if(!disposed&&loading&&generation==stamp)ready(stamp,TextToSpeech.ERROR);},2800);
    }
    private static int score(Voice v,Voice def){return TtsPolicy.score(v.getLocale(),v.isNetworkConnectionRequired(),
            v.getFeatures()!=null&&v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED),v.equals(def),v.getQuality());}
    private void ready(int stamp,int result){
        if(disposed||generation!=stamp||!loading)return;
        try{
            if(result==TextToSpeech.SUCCESS&&tts!=null){
                Set<Voice> available=tts.getVoices();Voice def=tts.getDefaultVoice();List<Voice> local=new ArrayList<>();
                if(available!=null)for(Voice v:available)if(score(v,def)>=0)local.add(v);
                if(def!=null&&score(def,def)>=0&&!local.contains(def))local.add(def);
                local.sort(Comparator.<Voice>comparingInt(v->score(v,def)).reversed().thenComparing(Voice::getName));
                if(!local.isEmpty()){
                    if(tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                        @Override public void onStart(String id){main.post(()->{if(matches(id)){if(!isolated.getAsBoolean())abort(OFFLINE);else active.started=true;}});}
                        @Override public void onDone(String id){main.post(()->{if(matches(id)){Reply r=active;clearActive();r.status.accept("");}});}
                        @Override public void onError(String id){main.post(()->retry(id));}
                        @Override public void onError(String id,int code){main.post(()->retry(id));}
                        @Override public void onStop(String id,boolean interrupted){main.post(()->{if(matches(id)){Reply r=active;clearActive();r.status.accept(FAILED);}});}
                    })==TextToSpeech.SUCCESS){
                        tts.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
                        tts.setSpeechRate(.92f);voices=local;loading=false;
                        Reply p=pending;pending=null;if(p!=null)play(p);return;
                    }
                }
            }
        }catch(RuntimeException ignored){}
        if(!candidates.isEmpty()){open(candidates.removeFirst());return;}
        loading=false;Reply p=pending;pending=null;if(p!=null)p.status.accept(UNAVAILABLE);
    }
    private boolean matches(String id){return active!=null&&id!=null&&id.equals(token);}
    void speak(String text,Consumer<String> status){
        quiet();
        if(disposed||text==null||text.isEmpty())return;
        if(!isolated.getAsBoolean()){status.accept(OFFLINE);return;}
        Reply r=new Reply(text,status);
        if(loading){pending=r;status.accept("Preparando la voz local…");return;}
        play(r);
    }
    private void retry(String id){if(matches(id)){Reply r=active;clearActive();if(r.started)r.status.accept(FAILED);else play(r);}}
    private void play(Reply r){
        if(!isolated.getAsBoolean()){r.status.accept(OFFLINE);return;}
        if(tts==null||voices.isEmpty()){r.status.accept(UNAVAILABLE);return;}
        while(r.nextVoice<voices.size()){
            Voice v=voices.get(r.nextVoice++);String id="chachi-"+(++serial);
            try{
                if(tts.setVoice(v)!=TextToSpeech.SUCCESS)continue;
                Voice chosen=tts.getVoice();if(chosen==null||!v.getName().equals(chosen.getName())||score(chosen,v)<0)continue;
                if(!isolated.getAsBoolean()){r.status.accept(OFFLINE);return;}
                active=r;token=id;
                if(tts.speak(r.text,TextToSpeech.QUEUE_FLUSH,null,id)!=TextToSpeech.SUCCESS){clearActive();continue;}
                r.status.accept("");long until=SystemClock.elapsedRealtime()+45000;
                timer=new Runnable(){public void run(){if(!matches(id))return;
                    if(!isolated.getAsBoolean()){abort(OFFLINE);return;}
                    if(SystemClock.elapsedRealtime()>=until){abort(FAILED);return;}
                    main.postDelayed(this,200);
                }};main.post(timer);return;
            }catch(RuntimeException e){clearActive();}
        }
        r.status.accept(FAILED);
    }
    private void abort(String message){Reply r=active;quiet();if(r!=null)r.status.accept(message);}
    private void clearActive(){active=null;token=null;if(timer!=null){main.removeCallbacks(timer);timer=null;}}
    void quiet(){pending=null;clearActive();if(tts!=null)try{tts.stop();}catch(RuntimeException ignored){}}
    void dispose(){disposed=true;generation++;quiet();if(tts!=null)try{tts.shutdown();}catch(RuntimeException ignored){}tts=null;}
}
