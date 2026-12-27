package app.chachi.companero;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.*;
import android.os.*;
import android.text.InputFilter;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.concurrent.*;

/** No agenda store, chat history, tools, files or audio passed to the provider. */
public final class OnlineActivity extends Activity {
    private static final String ENABLED="online_groq_enabled", KEY="online_groq_032_key";
    private static final int MIC=41;
    private static final ExecutorService NETWORK=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"chachi-ia");t.setDaemon(true);return t;});
    private final ChatProvider provider=new GroqProvider();
    private final Handler main=new Handler(Looper.getMainLooper());
    private Vault vault;
    private SharedPreferences prefs;
    private TextView state,answer;
    private EditText query;
    private Button mic,send,replay;
    private Voice voice;
    private String last="";
    private volatile boolean visible;
    private OnlineCall active;

    private boolean enabled(){return prefs.getBoolean(ENABLED,false)&&vault.has(KEY);}
    private int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    private TextView text(LinearLayout root,String value,int size){TextView v=new TextView(this);v.setText(value);v.setTextSize(size);v.setPadding(0,dp(4),0,dp(8));root.addView(v);return v;}
    private Button button(LinearLayout root,String title,Runnable action){Button b=new Button(this);b.setAllCaps(false);b.setText(title);b.setTextSize(20);b.setMinHeight(dp(54));root.addView(b);b.setOnClickListener(v->action.run());return b;}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        prefs=getSharedPreferences("conversacion_online",MODE_PRIVATE);vault=new Vault(this);
        voice=new Voice(this,()->visible&&enabled());
        ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);scroll.addView(root);setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets s=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());root.setPadding(dp(16)+s.left,dp(8)+s.top,dp(16)+s.right,dp(8)+s.bottom);return in;});scroll.requestApplyInsets();
        text(root,"Conversar con IA",30);
        text(root,"Internet opcional · Groq. Solo consultas públicas: no escribas nombres privados, datos personales, citas ni notas. Dictar no envía nada.",17);
        button(root,"Ajustes de IA",this::settings);
        query=new EditText(this);query.setSaveEnabled(false);query.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        query.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        query.setMinLines(2);query.setTextSize(21);query.setHint("Ejemplo: Cuéntame un cuento de un perro");
        query.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);query.setFilters(new InputFilter[]{new InputFilter.LengthFilter(PublicQuery.MAX)});root.addView(query);
        mic=button(root,"Dictar con Vosk local",this::microphone);
        send=button(root,"Revisar y enviar",this::review);
        state=text(root,"",17);state.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        answer=text(root,"",22);answer.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        replay=button(root,"Leer respuesta sin conexión",this::read);replay.setVisibility(View.GONE);
        button(root,"Volver a CHACHI local",this::finish);
        root.setFocusableInTouchMode(true);root.requestFocus();refresh();
    }
    @Override protected void onStart(){super.onStart();visible=true;}
    @Override protected void onStop(){
        super.onStop();visible=false;voice.cancel();voice.quiet();mic.setText("Dictar con Vosk local");
        if(active!=null){cancelRequest();state.setText("Consulta interrumpida. No se reenviará al volver.");}
        updateButtons();
    }
    @Override protected void onDestroy(){cancelRequest();voice.dispose();last="";super.onDestroy();}
    @Override public void onConfigurationChanged(android.content.res.Configuration config){super.onConfigurationChanged(config);getWindow().getDecorView().requestApplyInsets();}
    private void updateButtons(){mic.setEnabled(enabled()&&active==null);send.setEnabled(enabled()&&active==null);}
    private void refresh(){updateButtons();state.setText(enabled()?"IA habilitada. Solo se envía después de revisar y confirmar.":"IA desactivada. CHACHI local sigue disponible.");}
    private void cancelRequest(){OnlineCall job=active;active=null;if(job!=null){job.cancel();new Thread(job::close,"chachi-cancelar-ia").start();}}
    private void settings(){
        voice.cancel();voice.quiet();mic.setText("Dictar con Vosk local");
        String status=enabled()?"IA habilitada":"IA desactivada";
        new AlertDialog.Builder(this).setTitle("Ajustes de IA · Groq").setMessage(status+". Usa una clave de una cuenta Free, sin activar Developer ni agregar un medio de pago. No se probará la clave al guardarla.")
                .setPositiveButton(vault.has(KEY)?"Cambiar clave":"Agregar clave",(d,w)->keyDialog())
                .setNeutralButton(enabled()?"Desactivar":"Activar",(d,w)->{
                    if(enabled()){prefs.edit().putBoolean(ENABLED,false).apply();cancelRequest();last="";answer.setText("");replay.setVisibility(View.GONE);refresh();}
                    else if(vault.has(KEY))consent();else keyDialog();
                }).setNegativeButton(vault.has(KEY)?"Borrar clave":"Cerrar",(d,w)->{if(vault.has(KEY))eraseDialog();}).show();
    }
    private void consent(){new AlertDialog.Builder(this).setTitle("¿Habilitar consultas públicas?")
            .setMessage("Groq recibirá el texto exacto que revises y autorices. Nunca se adjuntan grabaciones, historial, notas o agenda. Usa solo consultas públicas y una cuenta Free. Puedes desactivar la IA cuando quieras.")
            .setNegativeButton("No activar",null).setPositiveButton("Habilitar IA",(d,w)->{if(vault.has(KEY))prefs.edit().putBoolean(ENABLED,true).apply();refresh();}).show();}
    private void eraseDialog(){new AlertDialog.Builder(this).setTitle("¿Borrar la clave de este teléfono?")
            .setMessage("CHACHI local seguirá disponible. Esto no revoca la clave de tu cuenta Groq.")
            .setNegativeButton("Conservar",null).setPositiveButton("Borrar",(d,w)->{
                prefs.edit().putBoolean(ENABLED,false).apply();cancelRequest();
                try{vault.put(KEY,"");refresh();}catch(Exception e){state.setText("La IA quedó desactivada. No se pudo borrar la clave.");}
                last="";answer.setText("");replay.setVisibility(View.GONE);
            }).show();}
    private void keyDialog(){
        cancelRequest();
        EditText entry=new EditText(this);entry.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        entry.setSaveEnabled(false);entry.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        entry.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);entry.setFilters(new InputFilter[]{new InputFilter.LengthFilter(185)});
        entry.setHint("Pega aquí la clave de Groq");
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Clave de Groq")
            .setMessage("Obtén la clave en la consola oficial y pégala solo aquí, no en un chat. Se guarda cifrada en este teléfono.")
            .setView(entry).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String secret=entry.getText().toString().trim();if(!PublicQuery.validKey(secret)){entry.setError("La clave no tiene el formato de Groq.");return;}
            try{vault.put(KEY,secret);prefs.edit().putBoolean(ENABLED,false).apply();dialog.dismiss();refresh();consent();}
            catch(Exception e){entry.setError("No pude guardar la clave de forma segura.");}
        }));dialog.setOnDismissListener(d->entry.setText(""));dialog.show();
    }
    private void microphone(){
        if(!enabled()||active!=null)return;
        if(voice.listening()){voice.stop();return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);return;}
        dictate();
    }
    private void dictate(){
        if(!visible||!enabled())return;
        voice.listen(s->{state.setText(s);mic.setText(voice.listening()?"Detener dictado":"Dictar con Vosk local");},s->{
            query.setText(s);mic.setText("Dictar con Vosk local");state.setText("Texto reconocido. Revísalo antes de enviar.");
        });
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
        super.onRequestPermissionsResult(request,permissions,results);
        if(request==MIC){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)dictate();else state.setText("Sin permiso de micrófono. Puedes escribir.");}
    }
    private void review(){
        if(!enabled()||active!=null)return;
        voice.cancel();voice.quiet();mic.setText("Dictar con Vosk local");
        String exact=query.getText().toString().trim();String why=PublicQuery.reject(exact);if(why!=null){state.setText(why);return;}
        new AlertDialog.Builder(this).setTitle("¿Enviar este texto a Groq?")
            .setMessage(exact+"\n\nConfirma solo si no contiene datos personales ni de tu agenda.")
            .setNegativeButton("Volver",null).setPositiveButton("Confirmar y enviar",(d,w)->send(exact)).show();
    }
    private boolean connected(){
        ConnectivityManager c=getSystemService(ConnectivityManager.class);if(c==null)return false;
        NetworkCapabilities n=c.getNetworkCapabilities(c.getActiveNetwork());
        return n!=null&&n.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }
    private void send(String exact){
        if(active!=null||!visible||!enabled()||PublicQuery.reject(exact)!=null)return;
        if(!connected()){state.setText("Sin Internet. No se envió nada. Puedes volver a CHACHI local.");return;}
        OnlineCall job=new OnlineCall();active=job;last="";answer.setText("");replay.setVisibility(View.GONE);
        state.setText("Usando Internet · Enviando solo esta consulta a "+provider.label()+"…");updateButtons();
        main.postDelayed(()->{if(active==job){cancelRequest();updateButtons();state.setText("Groq tardó demasiado. No se repetirá el envío automáticamente.");}},26000);
        NETWORK.execute(()->{
            String value=null,error=null;
            try{job.check();String secret=vault.get(KEY);
                if(!PublicQuery.validKey(secret))error="No hay una clave válida. Revísala en Ajustes de IA.";
                else value=provider.complete(exact,secret,job);
            }catch(GroqProvider.ProviderError e){error=e.getMessage();}catch(Exception e){error="No se pudo completar la consulta. Comprueba Internet y la clave; puedes usar CHACHI local.";}
            String result=value,message=error;
            main.post(()->{if(active!=job||job.cancelled()||!visible)return;active=null;updateButtons();if(result==null){state.setText(message);return;}
                last=result;answer.setText(result);replay.setVisibility(View.VISIBLE);
                if(voice.airplane())read();else state.setText("Respuesta de Groq. Para oírla sin enviar texto al motor con red activa, activa modo avión, apaga Wi-Fi y pulsa Leer respuesta sin conexión.");
            });
        });
    }
    private void read(){
        if(last.isEmpty())return;
        if(!voice.airplane()){state.setText("Activa modo avión y apaga Wi-Fi, luego pulsa Leer respuesta sin conexión.");return;}
        voice.cancel();mic.setText("Dictar con Vosk local");
        voice.speak(last,s->state.setText(s.isEmpty()?"Respuesta de Groq guardada solo en esta pantalla.":s));
    }
}
