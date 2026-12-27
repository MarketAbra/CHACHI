package app.chachi.voskdiag;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.media.*;
import android.os.*;
import android.system.Os;
import android.system.OsConstants;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.file.Path;
import java.util.Locale;
import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;

public final class MainActivity extends Activity {
    private static final int MIC=3,RATE=16000,LIMIT_MS=25000;
    private static final Object MODEL_LOCK=new Object();
    private static Session activeSession; // Enforces one worker even if the Activity is recreated.
    private TextView state,transcript,metrics;
    private Button start,stop;
    private Session current;
    private boolean foreground;

    private int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    private TextView line(LinearLayout box,String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);
        t.setPadding(0,dp(5),0,dp(8));box.addView(t);return t;}
    @Override public void onCreate(Bundle b){super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout pane=new LinearLayout(this);pane.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll=new ScrollView(this);scroll.addView(pane);setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets s=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            pane.setPadding(dp(16)+s.left,dp(12)+s.top,dp(16)+s.right,dp(16)+s.bottom);return in;});scroll.requestApplyInsets();
        line(pane,"Diagnóstico Vosk ES",30);line(pane,"Prueba independiente de CHACHI · sin conexión\nHabla después de «Te escucho». Usa solo frases ficticias.",17);
        line(pane,"Android "+Build.VERSION.RELEASE+" · ABI: "+String.join(", ",Build.SUPPORTED_ABIS)+"\nPágina: "+Os.sysconf(OsConstants._SC_PAGESIZE)+" bytes",15);
        start=new Button(this);start.setText("INICIAR ESCUCHA");start.setMinHeight(dp(56));pane.addView(start);start.setOnClickListener(v->requestMic());
        stop=new Button(this);stop.setText("DETENER ESCUCHA");stop.setEnabled(false);stop.setMinHeight(dp(56));pane.addView(stop);
        stop.setOnClickListener(v->{if(current!=null){stop.setEnabled(false);state.setText("Deteniendo la escucha…");current.end(false);}});
        state=line(pane,"Listo para comenzar.",20);state.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        transcript=line(pane,"",23);metrics=line(pane,"",16);
    }
    @Override protected void onStart(){super.onStart();foreground=true;}
    @Override protected void onStop(){foreground=false;if(current!=null)current.end(true);
        transcript.setText("");metrics.setText("");state.setText("Escucha cerrada. Pulsa Iniciar para repetir.");super.onStop();}
    private void requestMic(){if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);return;}begin();}
    @Override public void onRequestPermissionsResult(int req,String[] p,int[] a){super.onRequestPermissionsResult(req,p,a);
        if(req==MIC&&a.length>0&&a[0]==PackageManager.PERMISSION_GRANTED){if(foreground)begin();}
        else if(req==MIC)state.setText("Sin permiso de micrófono. Puedes concederlo en Ajustes > Aplicaciones.");}
    private void begin(){if(current!=null||!foreground)return;
        if(activeSession!=null){state.setText("La escucha anterior se está cerrando. Inténtalo otra vez en un momento.");return;}
        current=new Session();activeSession=current;
        start.setEnabled(false);stop.setEnabled(true);transcript.setText("");metrics.setText("");state.setText("Preparando Vosk… El primer inicio puede tardar más.");
        new Thread(current::work,"vosk-local").start();
    }
    private static long now(){return SystemClock.elapsedRealtime();}
    private static String text(String json,String field){try{return new JSONObject(json).optString(field,"").trim();}catch(org.json.JSONException e){return "";}}
    private static void append(StringBuilder b,String t){if(!t.isEmpty()&&b.length()<4000){if(b.length()>0)b.append(' ');b.append(t);}}
    private static int pss(){Debug.MemoryInfo mem=new Debug.MemoryInfo();Debug.getMemoryInfo(mem);return mem.getTotalPss();}
    private static String thermalLabel(int level){switch(level){
        case 0:return "sin limitación";case 1:return "leve";case 2:return "moderada";case 3:return "severa";
        case 4:return "crítica";case 5:return "emergencia";case 6:return "apagado";default:return "sin dato";}}
    private final class Session {
        final long tapped=now();volatile boolean stopping,discard;volatile long stopAt;
        AudioRecord published;
        synchronized void end(boolean hide){
            discard|=hide;if(!stopping)stopAt=now();stopping=true;
            stopAudio(published);
        }
        synchronized void open(AudioRecord ar) throws IOException {
            if(stopping)throw new InterruptedIOException("Cancelado");
            ar.startRecording();published=ar;
            if(ar.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IOException("No se pudo activar la grabación");
        }
        synchronized void close(AudioRecord ar){if(ar!=null){published=null;stopAudio(ar);try{ar.release();}catch(IllegalStateException ignored){}}}
        private void stopAudio(AudioRecord ar){if(ar!=null){try{if(ar.getRecordingState()==AudioRecord.RECORDSTATE_RECORDING)ar.stop();}catch(IllegalStateException ignored){}}}
        private void status(String s){runOnUiThread(()->{if(current==this&&foreground&&!discard&&!stopping)state.setText(s);});}
        void work(){StringBuilder collected=new StringBuilder();String error=null;AudioRecord mic=null;
            boolean opened=false,timeout=false;long ready=0,decoded=0;int before=pss(),peak=before;
            PowerManager pm=getSystemService(PowerManager.class);int thermal=pm==null?-1:pm.getCurrentThermalStatus();
            String phase="modelo";
            try {
                Path path;
                synchronized(MODEL_LOCK){path=ModelFiles.prepare(getNoBackupFilesDir().toPath().resolve("vosk"),
                        ()->getAssets().open(ModelFiles.NAME+".zip"),()->stopping);}
                if(stopping)throw new InterruptedIOException("Cancelado");
                try(Model model=new Model(path.toString());Recognizer r=new Recognizer(model,RATE)) {
                    peak=Math.max(peak,pss());
                    if(stopping)throw new InterruptedIOException("Cancelado");
                    phase="micrófono";
                    int min=AudioRecord.getMinBufferSize(RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
                    if(min<=0)throw new IOException("No admite audio mono de 16 kHz");
                    mic=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,RATE,AudioFormat.CHANNEL_IN_MONO,
                            AudioFormat.ENCODING_PCM_16BIT,Math.max(min,6400));
                    if(mic.getState()!=AudioRecord.STATE_INITIALIZED)throw new IOException("Micrófono no disponible o en uso");
                    open(mic);opened=true;ready=now();status("Te escucho…");long sample=ready+2000;
                    short[] buf=new short[1600];
                    while(!stopping){
                        if(now()-ready>=LIMIT_MS){timeout=true;break;}
                        int n=mic.read(buf,0,buf.length,AudioRecord.READ_BLOCKING);
                        if(n<0){if(stopping)break;throw new IOException("Lectura de audio falló ("+n+")");}
                        if(n>0&&!discard&&r.acceptWaveForm(buf,n))append(collected,text(r.getResult(),"text"));
                        if(now()>=sample){peak=Math.max(peak,pss());if(pm!=null)thermal=Math.max(thermal,pm.getCurrentThermalStatus());sample=now()+2000;}
                    }
                    close(mic);mic=null;
                    if(!discard){phase="reconocimiento";append(collected,text(r.getFinalResult(),"text"));decoded=now();}
                    peak=Math.max(peak,pss());if(pm!=null)thermal=Math.max(thermal,pm.getCurrentThermalStatus());
                }
            }catch(InterruptedIOException e){if(!stopping)error="No se pudo preparar el modelo Vosk.";}
            catch(LinkageError e){error="No se pudo cargar la biblioteca nativa Vosk/JNA en este teléfono.";}
            catch(IOException|RuntimeException e){if(!discard&&(!stopping||phase.equals("reconocimiento"))) {
                error=phase.equals("modelo")?"No se pudo cargar el modelo Vosk.":phase.equals("micrófono")?"Error de micrófono.":"Falló el reconocimiento local.";
                if(e instanceof IOException&&e.getMessage()!=null)error+=" "+e.getMessage();
            }}finally {close(mic);}
            final String result=discard?"":collected.toString();
            final String label=error!=null?error:!opened?"Escucha cancelada.":result.isEmpty()?"No se reconoció texto. Prueba otra frase.":timeout?"Tiempo máximo alcanzado (25 s).":"Escucha terminada.";
            final String stats=opened?String.format(Locale.ROOT,"Inicio a micrófono listo: %.2f s\nDetener a texto final: %s\nPSS proceso: %.0f → %.0f MiB (máximo muestreado)\nEstado térmico Android: %s",
                (ready-tapped)/1000.0,stopAt>0&&decoded>0?String.format(Locale.ROOT,"%.2f s",Math.max(0,decoded-stopAt)/1000.0):"no medido",before/1024.0,peak/1024.0,thermalLabel(thermal)):"";
            runOnUiThread(()->{if(activeSession==this)activeSession=null;if(current!=this)return;
                current=null;start.setEnabled(true);stop.setEnabled(false);
                if(foreground&&!discard){state.setText(label);transcript.setText(result);metrics.setText(stats);}});
        }
    }
}
