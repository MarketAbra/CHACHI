package app.chachi.companero;

import android.content.Context;
import android.content.Intent;
import android.media.*;
import android.os.*;
import android.speech.*;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.json.*;
import org.vosk.Model;
import org.vosk.Recognizer;

final class SpeechInput {
    private static final int RATE=16000, ACTIVE_MS=20000, TAIL_MS=140;
    private static final ExecutorService AUDIO=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"chachi-audio-local");t.setDaemon(true);return t;});
    private final Context context;
    private final Handler main;
    private final BooleanSupplier offline;
    private Job current;
    private boolean avoidAndroid;
    private final boolean onlyVosk;

    SpeechInput(Context context,Handler main,BooleanSupplier offline){this(context,main,offline,false);}
    SpeechInput(Context context,Handler main,BooleanSupplier offline,boolean onlyVosk){this.context=context;this.main=main;this.offline=offline;this.onlyVosk=onlyVosk;}
    boolean listening(){return current!=null;}
    void listen(Consumer<String> status,Consumer<String> text){
        if(current!=null)cancel();
        if(!offline.getAsBoolean()){status.accept(onlyVosk?"El dictado solo está disponible con la pantalla abierta. Puedes escribir.":"Por privacidad, activa el modo avión y apaga el Wi-Fi. También puedes escribir.");return;}
        Job j=new Job(status,text);current=j;status.accept("Preparando micrófono…");main.post(j.watchdog);
        if(VoiceFlow.choose(true,!onlyVosk&&!avoidAndroid&&androidAvailable(),voskPossible())==VoiceFlow.Engine.ANDROID)checkAndroid(j);
        else selectVosk(j);
    }
    private boolean androidAvailable(){try{return SpeechRecognizer.isOnDeviceRecognitionAvailable(context);}catch(RuntimeException e){return false;}}
    private static boolean voskPossible(){return android.os.Process.is64Bit()&&Arrays.asList(Build.SUPPORTED_64_BIT_ABIS).contains("arm64-v8a");}
    void stop(){
        Job j=current;if(j==null)return;
        if(!j.flow.acceptsAudio()){finish(j,"", "Escucha detenida. Puedes volver a hablar o escribir.");return;}
        j.end(false);j.status.accept("Entendiendo tu frase…");
    }
    void cancel(){Job j=current;if(j!=null)finish(j,"",null);}
    private void finish(Job j,String text,String message){
        if(current!=j)return;
        if(!offline.getAsBoolean()&&!text.isEmpty()){text="";message="Se interrumpió la escucha porque cambió la conexión. Puedes escribir.";}
        current=null;j.end(true);main.removeCallbacks(j.watchdog);destroyAndroid(j);
        if(!text.isEmpty())j.text.accept(text);
        else if(message!=null)j.status.accept(message);
    }
    private static void closePfd(ParcelFileDescriptor p){if(p!=null)try{p.close();}catch(IOException ignored){}}
    private void destroyAndroid(Job j){
        SpeechRecognizer r=j.android;j.android=null;
        if(r!=null){try{r.cancel();}catch(RuntimeException ignored){}try{r.destroy();}catch(RuntimeException ignored){}}
        closePfd(j.reader);closePfd(j.writer);j.reader=null;j.writer=null;
    }
    private void selectVosk(Job j){
        if(current!=j||j.flow.stopped())return;
        j.checking=false;destroyAndroid(j);
        if(VoiceFlow.choose(offline.getAsBoolean(),false,voskPossible())!=VoiceFlow.Engine.VOSK){
            finish(j,"","No hay un motor local disponible. Puedes escribir.");return;
        }
        AUDIO.execute(()->run(j,false));
    }
    private void checkAndroid(Job j){
        if(onlyVosk){selectVosk(j);return;}
        try{
            j.checking=true;
            SpeechRecognizer r=SpeechRecognizer.createOnDeviceSpeechRecognizer(context);j.android=r;
            ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createPipe();j.reader=pipe[0];j.writer=pipe[1];
            Os.fcntlInt(j.writer.getFileDescriptor(),OsConstants.F_SETFL,OsConstants.O_NONBLOCK);
            j.request=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"es-US")
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE,j.reader)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT,1)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING,AudioFormat.ENCODING_PCM_16BIT)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE,RATE)
                    .putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION,RecognizerIntent.EXTRA_AUDIO_SOURCE);
            r.setRecognitionListener(listener(j,r));
            main.postDelayed(()->{if(current==j&&j.checking)selectVosk(j);},1700);
            r.checkRecognitionSupport(j.request,context.getMainExecutor(),new RecognitionSupportCallback(){
                @Override public void onSupportResult(RecognitionSupport s){
                    if(current!=j||!j.checking)return;
                    boolean local=s.getInstalledOnDeviceLanguages().stream().anyMatch(l->"es-US".equalsIgnoreCase(l.replace('_','-')));
                    if(!local||!offline.getAsBoolean()){selectVosk(j);return;}
                    j.checking=false;AUDIO.execute(()->run(j,true));
                }
                @Override public void onError(int error){if(current==j&&j.checking)selectVosk(j);}
            });
        }catch(IOException|RuntimeException|ErrnoException e){selectVosk(j);}
    }
    private RecognitionListener listener(Job j,SpeechRecognizer r){return new RecognitionListener(){
        private boolean active(){return current==j&&j.android==r;}
        @Override public void onReadyForSpeech(Bundle b){}
        @Override public void onBeginningOfSpeech(){}
        @Override public void onRmsChanged(float v){}
        @Override public void onBufferReceived(byte[] bytes){}
        @Override public void onEndOfSpeech(){}
        @Override public void onPartialResults(Bundle b){}
        @Override public void onEvent(int event,Bundle b){}
        @Override public void onSegmentResults(Bundle b){
            if(!active()||!offline.getAsBoolean()||!j.flow.acceptsFinal()||b==null)return;
            ArrayList<String> names=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if(names!=null&&!names.isEmpty())append(j.androidText,names.get(0));
        }
        @Override public void onEndOfSegmentedSession(){
            if(!active())return;
            if(j.voiceClosed){String t=j.androidText.toString();finish(j,t,t.isEmpty()?"No entendí la frase. Puedes intentar otra vez o escribir.":null);}
            else androidFailed(j);
        }
        @Override public void onResults(Bundle b){if(active())androidFailed(j);}
        @Override public void onError(int code){if(active())androidFailed(j);}
    };}
    private void androidFailed(Job j){
        avoidAndroid=true;
        if(j.checking){selectVosk(j);return;}
        // Once the cue has sounded, another engine must not ask the user to re-speak in the same session.
        finish(j,"","El motor Android no completó la prueba local. Pulsa Hablar para probar Vosk o escribe.");
    }
    private static void append(StringBuilder b,String s){if(s==null||s.trim().isEmpty()||b.length()>=480)return;
        if(b.length()>0)b.append(' ');b.append(s.trim());if(b.length()>480)b.setLength(480);}
    private void startAndroid(Job j)throws IOException,InterruptedException {
        CountDownLatch done=new CountDownLatch(1);boolean[] started={false};
        main.post(()->{try{if(current==j&&j.android!=null&&offline.getAsBoolean()&&!j.flow.stopped()){
            j.android.startListening(j.request);started[0]=true;
        }}catch(RuntimeException ignored){}finally{done.countDown();}});
        if(!done.await(1200,TimeUnit.MILLISECONDS)||!started[0])throw new IOException("Android no inició");
    }
    private static void stopAudio(AudioRecord mic){if(mic!=null)try{if(mic.getRecordingState()==AudioRecord.RECORDSTATE_RECORDING)mic.stop();}catch(RuntimeException ignored){}}
    private void run(Job j,boolean android){
        AudioRecord mic=null;Model model=null;Recognizer vosk=null;String failure=null;StringBuilder text=new StringBuilder();
        ParcelFileDescriptor out=android?j.writer:null;boolean completed=false;
        try{
            if(j.flow.stopped())return;
            if(android&&out==null)throw new IOException("Falta el conducto de audio");
            if(!android){Path path=ModelFiles.prepare(context.getNoBackupFilesDir().toPath().resolve("chachi-voz"),
                    ()->context.getAssets().open(ModelFiles.NAME+".zip"),j.flow::stopped);
                if(j.flow.stopped())return;model=new Model(path.toString());vosk=new Recognizer(model,RATE);}
            if(j.flow.stopped()||!offline.getAsBoolean())return;
            int min=AudioRecord.getMinBufferSize(RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if(min<=0)throw new IOException("Formato de micrófono no disponible");
            mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,6400));
            if(mic.getState()!=AudioRecord.STATE_INITIALIZED)throw new IOException("Micrófono no disponible");
            // Validate that recording can start, then stop it BEFORE playback. No frames are read here.
            synchronized(j){if(j.flow.stopped())return;mic.startRecording();j.mic=mic;
                if(mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IOException("Micrófono no disponible");
                mic.stop();}
            if(!j.flow.prepared()||!j.flow.beginCue())return;
            cue(j.flow); // No recording and no speech service listening during the cue or its tail.
            if(j.flow.stopped()||!offline.getAsBoolean())return;
            if(android)startAndroid(j);
            synchronized(j){if(j.flow.stopped()||!offline.getAsBoolean())return;mic.startRecording();
                if(mic.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IOException("Micrófono no disponible");}
            if(!j.flow.afterCue())return;
            j.started=SystemClock.elapsedRealtime();main.post(()->{if(current==j&&j.flow.acceptsAudio())j.status.accept("Te escucho…");});
            short[] samples=new short[800];byte[] pcm=new byte[samples.length*2];
            while(j.flow.acceptsAudio()&&offline.getAsBoolean()&&SystemClock.elapsedRealtime()-j.started<ACTIVE_MS){
                int n=mic.read(samples,0,samples.length,AudioRecord.READ_BLOCKING);
                if(!j.flow.acceptsAudio()||!offline.getAsBoolean())break;
                if(n<0)throw new IOException("Error al leer el micrófono");if(n==0)continue;
                if(android){for(int a=0;a<n;a++){pcm[2*a]=(byte)samples[a];pcm[2*a+1]=(byte)(samples[a]>>>8);}sendPcm(j,out,pcm,2*n);}
                else if(vosk.acceptWaveForm(samples,n))append(text,result(vosk.getResult()));
            }
            j.end(false);if(!offline.getAsBoolean()||!j.flow.acceptsFinal())return;
            if(vosk!=null)append(text,result(vosk.getFinalResult()));completed=true;
        }catch(IOException|RuntimeException|LinkageError|InterruptedException|ErrnoException e){failure=android?"No se pudo abrir el motor Android local.":"No se pudo iniciar Vosk, el micrófono o la señal sonora.";}
        finally{
            synchronized(j){stopAudio(mic);j.mic=null;if(mic!=null)try{mic.release();}catch(RuntimeException ignored){}}
            if(vosk!=null)try{vosk.close();}catch(RuntimeException ignored){}
            if(model!=null)try{model.close();}catch(RuntimeException ignored){}
            if(android){j.voiceClosed=true;closePfd(out);}
            final String got=text.toString(),err=failure;final boolean done=completed;
            main.post(()->{
                if(current!=j)return;
                if(!offline.getAsBoolean()){finish(j,"","Se interrumpió la escucha porque cambió la conexión. Puedes escribir.");return;}
                if(android&&!done&&err!=null&&j.flow.mayFallback()){avoidAndroid=true;selectVosk(j);return;}
                if(android&&done){main.postDelayed(()->{if(current==j)androidFailed(j);},3000);return;}
                if(android&&err!=null)avoidAndroid=true;
                finish(j,done?got:"",err==null?"No entendí la frase. Puedes intentar otra vez o escribir.":err+(android?" Pulsa Hablar para probar Vosk o escribe.":" Puedes escribir."));
            });
        }
    }
    private static String result(String json){try{return new JSONObject(json).optString("text","");}catch(JSONException e){return "";}}
    private static void sendPcm(Job j,ParcelFileDescriptor out,byte[] pcm,int size)throws IOException,ErrnoException {
        long end=SystemClock.elapsedRealtime()+1100;
        for(int offset=0;offset<size&&j.flow.acceptsAudio();){
            int n=0;try{n=Os.write(out.getFileDescriptor(),pcm,offset,size-offset);}catch(ErrnoException e){if(e.errno!=OsConstants.EAGAIN&&e.errno!=OsConstants.EINTR)throw e;}
            if(n>0)offset+=n;
            else{if(SystemClock.elapsedRealtime()>end)throw new IOException("El motor no acepta audio local por conducto");SystemClock.sleep(10);}
        }
    }
    private static void cue(VoiceFlow flow)throws IOException {
        // A short, windowed two-note tone; follows Android media volume without overriding mute.
        int hz=24000;short[] tone=new short[hz*116/1000];
        for(int i=0;i<tone.length;i++){double t=i/(double)hz;double env=Math.min(1,Math.min(i,tone.length-1-i)/(hz*.012));
            double wave=.72*Math.sin(2*Math.PI*780*t)+.28*Math.sin(2*Math.PI*1040*t);
            tone[i]=(short)(15500*env*wave);}
        AudioTrack a=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(hz).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(tone.length*2).setTransferMode(AudioTrack.MODE_STATIC).build();
        try{
            if(a.write(tone,0,tone.length,AudioTrack.WRITE_BLOCKING)!=tone.length)throw new IOException("Señal sonora incompleta");
            if(flow.stopped())return;a.play();long limit=SystemClock.elapsedRealtime()+850;
            while(!flow.stopped()&&a.getPlaybackHeadPosition()<tone.length){if(SystemClock.elapsedRealtime()>limit)throw new IOException("No se pudo reproducir la señal sonora");SystemClock.sleep(8);}
        }finally{a.release();}
        long tail=SystemClock.elapsedRealtime()+TAIL_MS;while(!flow.stopped()&&SystemClock.elapsedRealtime()<tail)SystemClock.sleep(10);
    }
    private final class Job {
        final VoiceFlow flow=new VoiceFlow();final Consumer<String> status,text;final long begin=SystemClock.elapsedRealtime();
        volatile long started;volatile boolean voiceClosed;boolean checking;
        AudioRecord mic;SpeechRecognizer android;ParcelFileDescriptor reader;volatile ParcelFileDescriptor writer;Intent request;
        final StringBuilder androidText=new StringBuilder();
        Job(Consumer<String> status,Consumer<String> text){this.status=status;this.text=text;}
        synchronized void end(boolean cancel){flow.stop(cancel);stopAudio(mic);}
        final Runnable watchdog=new Runnable(){@Override public void run(){
            if(current!=Job.this)return;long now=SystemClock.elapsedRealtime();
            if(!offline.getAsBoolean()){finish(Job.this,"","Se interrumpió la escucha porque cambió la conexión. Puedes escribir.");return;}
            if(started==0&&now-begin>32000||started>0&&now-started>ACTIVE_MS+5000){finish(Job.this,"","Se agotó el tiempo de escucha. Puedes volver a hablar o escribir.");return;}
            main.postDelayed(this,150);
        }};
    }
}
