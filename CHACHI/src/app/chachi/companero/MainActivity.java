package app.chachi.companero;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int BG=0xfff5f1e8, INK=0xff192e29, GREEN=0xff154a3e, PALE=0xffe0eade, WHITE=0xfffdfcf7, BROWN=0xff693f2e;
    private final Locale es=Locale.forLanguageTag("es-CL");
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ArrayList<JSONObject> recent=new ArrayList<>();
    private LinearLayout panel, answerBox;
    private TextView answer;
    private Button talk;
    private EditText input;
    private Remote remote;
    private Voice voice;
    private String screen="", last="", providerNotice="";
    private int turn=0, story, joke, anecdote;
    private boolean busy, admin, testing;
    private static final int MIC=10, ADMIN=11, NOTIFY=12;

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved); remote=new Remote(this); voice=new Voice(this);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        Reminders.channel(this); Reminders.restore(this);
        if(getIntent().getBooleanExtra("agenda",false)) agenda(); else home();
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(i.getBooleanExtra("agenda",false))agenda();}
    @Override protected void onStop(){
        super.onStop(); if(voice!=null){voice.cancel();voice.quiet();}
        turn++;busy=false;recent.clear();
        boolean wasAdmin=admin;admin=false;
        if(wasAdmin && screen.startsWith("admin"))home();
    }
    @Override protected void onDestroy(){voice.dispose();worker.shutdownNow();super.onDestroy();}
    @Override public void onBackPressed(){if(!screen.equals("home"))home();else super.onBackPressed();}
    private int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+0.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private void page(String id,String title,String info){
        if(!id.equals(screen)){turn++;busy=false;voice.cancel();voice.quiet();}
        if(!id.startsWith("admin"))admin=false;
        screen=id; answer=null;answerBox=null;talk=null;input=null;
        if(id.startsWith("admin"))getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);scroll.addView(panel);
        scroll.setOnApplyWindowInsetsListener((v,in)->{
            android.graphics.Insets safe=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            panel.setPadding(dp(20)+safe.left,dp(16)+safe.top,dp(20)+safe.right,dp(24)+safe.bottom);return in;
        });
        setContentView(scroll);scroll.requestApplyInsets();
        text(panel,title,35,true,INK); if(!info.isEmpty())text(panel,info,18,false,INK);
    }
    private TextView text(LinearLayout on,String s,int size,boolean bold,int color){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setLineSpacing(dp(3),1f);
        if(bold)v.setTypeface(null,Typeface.BOLD); v.setPadding(0,dp(6),0,dp(8));on.addView(v);return v;
    }
    private Button button(LinearLayout on,String title,boolean important,Runnable action){
        Button b=new Button(this);b.setAllCaps(false);b.setText(title);b.setTextSize(important?23:19);b.setGravity(android.view.Gravity.CENTER_VERTICAL|android.view.Gravity.CENTER_HORIZONTAL);
        b.setTextColor(important?WHITE:INK);b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x33244434),shape(important?GREEN:PALE,18),null));
        b.setPadding(dp(14),dp(11),dp(14),dp(11));b.setMinHeight(dp(important?70:56));b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);on.addView(b,lp);return b;
    }
    private EditText field(LinearLayout on,String hint,String current,int type,int size){
        text(on,hint,16,true,INK);
        EditText e=new EditText(this);e.setTextColor(INK);e.setTextSize(19);e.setInputType(type);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(size)});
        e.setText(current);e.setHint(hint);e.setSaveEnabled(false);on.addView(e,new LinearLayout.LayoutParams(-1,-2));return e;
    }
    private LinearLayout box(LinearLayout where){
        LinearLayout b=new LinearLayout(this);b.setOrientation(LinearLayout.VERTICAL);b.setPadding(dp(14),dp(8),dp(14),dp(10));b.setBackground(shape(WHITE,18));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);where.addView(b,lp);return b;
    }
    private void output(String initial){answerBox=box(panel);answer=text(answerBox,initial,21,false,INK);answer.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);}
    private void show(String value){last=value;if(answer!=null){answer.setText(value);if(answerBox.getChildCount()>1)answerBox.removeViews(1,answerBox.getChildCount()-1);}}
    private void say(String value){show(value);voice.speak(value);}
    private void home(){
        page("home","CHACHI","Hola, qué gusto acompañarte.");
        talk=button(panel,"Hablar",true,()->microphone());
        button(panel,"Escribir",false,()->conversation(true));
        button(panel,"Conversar",false,()->conversation(false));
        button(panel,"Cuentos y entretenimiento",false,()->entertain());
        button(panel,"Mis compromisos",false,()->agenda());
        output("Puedes decir: «Cuéntame un chiste» o «¿Qué compromisos tengo hoy?».");
        TextView adminLink=text(panel,"Configuración familiar",16,false,GREEN);adminLink.setMinHeight(dp(48));adminLink.setOnClickListener(v->unlock());adminLink.setFocusable(true);
    }
    private void conversation(boolean focus){
        page("chat","Conversar","Escribe una pregunta o pide «busca noticias de Chile». No incluyas nombres privados, teléfonos ni información médica.");
        talk=button(panel,"Hablar sin conexión",true,()->microphone());
        input=field(panel,"Tu mensaje por escrito","",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|InputType.TYPE_TEXT_FLAG_MULTI_LINE,480);
        EditText editor=input;
        button(panel,"Enviar mensaje",true,()->send(editor,false));
        button(panel,"Buscar en internet",false,()->send(editor,true));
        output(last.isEmpty()?"¿De qué te gustaría conversar?":last);
        button(panel,"Escuchar respuesta",false,()->{ if(!last.isEmpty()&&!voice.speak(last)) toast("No hay voz local de español de Estados Unidos disponible."); });
        button(panel,"Nueva conversación",false,()->{turn++;busy=false;recent.clear();editor.setText("");show("Empecemos de nuevo. ¿De qué te gustaría conversar?");});
        button(panel,"Volver al inicio",false,()->home());
        if(focus)editor.requestFocus();
    }
    private void send(EditText editor,boolean seek){
        if(busy){toast("Ya estoy respondiendo.");return;}
        String s=editor.getText().toString().trim(); if(s.isEmpty()){show("Escribe primero una pregunta.");return;}
        editor.setText(""); ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(editor.getWindowToken(),0);
        answer(s,false,seek);
    }
    private void microphone(){
        if(busy){toast("Espera a que termine la respuesta.");return;}
        if(voice.listening()){voice.stop();return;}
        if(!voice.airplane()){show("Para proteger la voz, activa modo avión y apaga Wi-Fi. Con internet puedes escribir.");return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);return;}
        startMic();
    }
    private void startMic(){
        voice.listen(status->{show(status);if(talk!=null)talk.setText(voice.listening()?"Detener escucha":"Hablar");}, spoken->{
            if(talk!=null)talk.setText("Hablar");answer(spoken,true,false);
        });
        if(voice.listening() && talk!=null){talk.setText("Detener escucha");show("Preparando el micrófono…");}
    }
    private void answer(String inputText,boolean spoken,boolean seek){
        if(busy)return;String n=Local.words(inputText);
        if(Local.agenda(n)){
            if(n.matches("(?s).*(recuerdame|agendar|agrega|anota|programa|crear|nueva cita).*")){
                String title=inputText.replaceFirst("(?iu)^\\s*(recu[eé]rdame|agendar|agrega|anota|programa)\\s*", "");
                editAgenda(null,Remote.compact(title,100));return;
            }
            if(!screen.equals("agenda"))agenda();
            List<Reminders.Item> items=readAgenda(); if(items==null)return;
            String summary=agendaSummary(items,n);
            if(!voice.online()&&voice.airplane())say(summary);else{show(summary);voice.speak("Estos son tus compromisos. Los puedes ver en pantalla.");}return;
        }
        if(!seek){
            if(n.matches("(?s).*\\b(chistes?|broma)\\b.*")){say(Local.JOKES[joke++%Local.JOKES.length]);return;}
            if(n.matches("(?s).*\\b(cuentos?|historias?)\\b.*")){say(Local.STORIES[story++%Local.STORIES.length]);return;}
            if(n.matches("(?s).*\\b(anecdotas?|curiosidades)\\b.*")){say(Local.ANECDOTES[anecdote++%Local.ANECDOTES.length]);return;}
            if(n.matches("[¡!¿? .]*(hola|buenos dias|buenas tardes|buenas noches)[¡!¿? .]*")){say("Hola, qué gusto acompañarte. ¿Te cuento un chiste o vemos tus compromisos?");return;}
        }
        boolean search=seek||Local.lookup(n);
        if(spoken||!voice.online()){
            if(search)say("Estoy sin conexión y no puedo verificar información actualizada. Podemos escuchar un cuento o mirar tus compromisos.");
            else say("Te escuché: «"+inputText+"». Sin internet puedo contarte algo entretenido o ayudarte con tus compromisos.");
            return;
        }
        if(!Local.canSend(inputText)){say("No envié ese texto. Parece contener datos privados o de agenda. Puedes reformular la pregunta sin esos datos.");return;}
        if(!remote.accepted() || !remote.available()){say("La conversación por internet no está disponible ahora. En configuración familiar puedes revisar el servicio. Mientras tanto podemos seguir sin internet.");return;}
        if(search && !remote.searchEnabled()){say("Aún no tengo búsqueda web configurada. No puedo confirmar que esa información esté actualizada.");return;}
        if(!screen.equals("chat"))conversation(false);
        busy=true;final int ticket=++turn;
        say(search?"Déjame averiguarlo.":"Un momento, estoy preparando una respuesta.");
        final JSONArray context=new JSONArray();for(JSONObject o:recent)context.put(o);
        worker.submit(()->{
            String message="";List<Remote.Source> got=null;
            try{
                if(search)got=remote.search(inputText,false);
                if(!search||(got!=null&&!got.isEmpty())) message=remote.respond(inputText,context,got);
            }catch(Exception ignored){}
            final String result=message;final List<Remote.Source> links=got;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed()||ticket!=turn)return; busy=false;
                if(result.isEmpty()){
                    say(search?"No pude confirmar ese dato con las fuentes disponibles.":"No pude completar la conversación por internet. Podemos escuchar un cuento o revisar tus compromisos.");
                }else{
                    say(result);
                    if(!search && !Local.privateText(result))try{
                        recent.add(new JSONObject().put("role","user").put("content",inputText));
                        recent.add(new JSONObject().put("role","assistant").put("content",Remote.compact(result,700)));
                        while(recent.size()>4)recent.remove(0);
                        while(!recent.isEmpty()&&!recent.get(0).optString("role").equals("user"))recent.remove(0);
                    }catch(Exception ignored){}
                }
                if(links!=null&&!links.isEmpty()&&answerBox!=null){
                    text(answerBox,"Fuentes consultadas",17,true,INK);
                    for(Remote.Source s:links){
                        text(answerBox,s.title+(s.date.isEmpty()?" · fecha no informada":" · "+s.date)+"\n"+s.link,15,false,INK).setTextIsSelectable(true);
                    }
                }
            });
        });
    }
    private void entertain(){
        page("fun","Para entretenernos","Elige algo para escuchar, también sin conexión.");
        button(panel,"Cuéntame un cuento",true,()->say(Local.STORIES[story++%Local.STORIES.length]));
        button(panel,"Cuéntame un chiste",false,()->say(Local.JOKES[joke++%Local.JOKES.length]));
        button(panel,"Una anécdota",false,()->say(Local.ANECDOTES[anecdote++%Local.ANECDOTES.length]));
        output("¿Con qué empezamos?");button(panel,"Detener la lectura",false,()->voice.quiet());button(panel,"Volver al inicio",false,()->home());
    }
    private List<Reminders.Item> readAgenda(){try{return Reminders.load(this);}catch(Exception e){toast("No pude leer la agenda. No se modificaron los datos.");return null;}}
    private String date(long ms){return new SimpleDateFormat("EEEE d 'de' MMMM 'a las' HH:mm",es).format(new Date(ms));}
    private String agendaSummary(List<Reminders.Item> items,String filter){
        Calendar end=Calendar.getInstance();end.set(Calendar.HOUR_OF_DAY,0);end.set(Calendar.MINUTE,0);end.set(Calendar.SECOND,0);end.set(Calendar.MILLISECOND,0);
        long current=System.currentTimeMillis(),from=current,to=Long.MAX_VALUE;
        if(filter.contains("hoy")){from=end.getTimeInMillis();end.add(Calendar.DAY_OF_YEAR,1);to=end.getTimeInMillis();}
        else if(filter.contains("manana")){end.add(Calendar.DAY_OF_YEAR,1);from=end.getTimeInMillis();end.add(Calendar.DAY_OF_YEAR,1);to=end.getTimeInMillis();}
        StringBuilder b=new StringBuilder();int count=0;
        for(Reminders.Item x:items)if(x.at>=from&&x.at<to&&count++<5)b.append(x.text).append(", ").append(date(x.at)).append(". ");
        return b.length()==0?"No tienes compromisos para ese período.":"Tus compromisos: "+b;
    }
    private void agenda(){
        page("agenda","Mis compromisos","Se guardan en este teléfono y no se envían a la IA.");
        button(panel,"Agregar compromiso",true,()->editAgenda(null,""));
        output("Aquí puedes revisar tus compromisos.");
        List<Reminders.Item> list=readAgenda();
        if(list!=null){
            if(list.isEmpty())text(panel,"Todavía no hay compromisos guardados.",19,false,INK);
            for(Reminders.Item x:list){
                LinearLayout line=box(panel);text(line,x.text,21,true,INK);text(line,date(x.at)+(x.at<System.currentTimeMillis()?" · pasado":""),18,false,INK);
                button(line,"Editar este compromiso",false,()->editAgenda(x,x.text));
                button(line,"Eliminar este compromiso",false,()->new AlertDialog.Builder(this).setTitle("¿Eliminar compromiso?").setMessage(x.text+" · "+date(x.at)).setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(a,b)->remove(x)).show());
            }
        }
        if(!notifications())button(panel,"Activar notificaciones",false,()->requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},NOTIFY));
        if(!Reminders.alarms(this).canScheduleExactAlarms())button(panel,"Permitir avisos a la hora exacta",false,()->{
            try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}catch(RuntimeException e){toast("Android no abrió el ajuste de alarmas.");}
        });
        button(panel,"Volver al inicio",false,()->home());
    }
    @Override protected void onResume(){super.onResume();if(screen.equals("agenda")){Reminders.restore(this);agenda();}}
    private boolean notifications(){return checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED && getSystemService(NotificationManager.class).areNotificationsEnabled() && getSystemService(NotificationManager.class).getNotificationChannel(Reminders.CHANNEL).getImportance()!=NotificationManager.IMPORTANCE_NONE;}
    private void remove(Reminders.Item x){
        List<Reminders.Item> list=readAgenda(); if(list==null)return;
        try{ list.removeIf(y->y.id==x.id);Reminders.save(this,list);Reminders.cancel(this,x.id);agenda();show("Compromiso eliminado."); }catch(Exception e){toast("No se pudo eliminar el compromiso.");}
    }
    private void editAgenda(Reminders.Item old,String title){
        page("editar",old==null?"Nuevo compromiso":"Editar compromiso","Verifica el título, el día y la hora antes de guardar.");
        final Calendar when=Calendar.getInstance();when.setTimeInMillis(old==null?System.currentTimeMillis()+3600000:old.at);when.set(Calendar.SECOND,0);when.set(Calendar.MILLISECOND,0);
        EditText name=field(panel,"Nombre del compromiso",title,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,100);
        TextView stamp=text(panel,date(when.getTimeInMillis()),23,true,INK);
        button(panel,"Elegir fecha",false,()->new DatePickerDialog(this,(view,y,m,d)->{when.set(y,m,d);stamp.setText(date(when.getTimeInMillis()));},when.get(Calendar.YEAR),when.get(Calendar.MONTH),when.get(Calendar.DAY_OF_MONTH)).show());
        button(panel,"Elegir hora",false,()->new TimePickerDialog(this,(view,h,m)->{when.set(Calendar.HOUR_OF_DAY,h);when.set(Calendar.MINUTE,m);stamp.setText(date(when.getTimeInMillis()));},when.get(Calendar.HOUR_OF_DAY),when.get(Calendar.MINUTE),true).show());
        button(panel,"Revisar antes de guardar",true,()->{
            final String entry=name.getText().toString().trim();final long at=when.getTimeInMillis();
            if(entry.isEmpty()){toast("Escribe un nombre para el compromiso.");return;}if(at<=System.currentTimeMillis()){toast("Elige una fecha y hora futuras.");return;}
            String sound="Confirma por favor: "+date(at)+". ¿Quieres guardar el compromiso?";
            voice.speak(sound);
            new AlertDialog.Builder(this).setTitle("Confirmar compromiso").setMessage(entry+"\n\n"+date(at)+"\n\n¿Quieres guardarlo?").setNegativeButton("Volver",null).setPositiveButton("Guardar",(a,b)->saveItem(old,entry,at)).show();
        });
        button(panel,"Volver a mis compromisos",false,()->agenda());
    }
    private void saveItem(Reminders.Item old,String title,long at){
        List<Reminders.Item> list=readAgenda();if(list==null)return;int id=1;for(Reminders.Item x:list)id=Math.max(id,x.id+1);
        if(old!=null){id=old.id;list.removeIf(x->x.id==old.id);}
        Reminders.Item item=new Reminders.Item(id,title,at);list.add(item);
        try{Reminders.save(this,list);}catch(Exception e){toast("No pude guardar el compromiso. Intenta otra vez.");return;}
        String status;
        try{
            Reminders.cancel(this,item.id);boolean exact=Reminders.schedule(this,item);
            status=!notifications()?"Guardado. No podrás ver el aviso hasta permitir notificaciones.":exact?"Compromiso guardado y aviso programado.":"Compromiso guardado. El aviso puede retrasarse; Android no permite alarmas exactas todavía.";
        }catch(RuntimeException e){status="Compromiso guardado, pero Android no pudo programar el aviso.";}
        agenda();say(status);
    }
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    private void unlock(){
        KeyguardManager lock=getSystemService(KeyguardManager.class);
        if(!lock.isDeviceSecure()){toast("Configura primero un PIN o patrón de bloqueo en Ajustes de Android.");return;}
        Intent i=lock.createConfirmDeviceCredentialIntent("Configuración familiar","Usa el desbloqueo del HONOR. CHACHI no recibe tu PIN.");
        if(i!=null)startActivityForResult(i,ADMIN);
    }
    @Override protected void onActivityResult(int req,int code,Intent data){super.onActivityResult(req,code,data);if(req==ADMIN&&code==RESULT_OK){admin=true;settings();}}
    @Override public void onRequestPermissionsResult(int req,String[] p,int[] a){
        super.onRequestPermissionsResult(req,p,a);
        if(req==MIC){if(a.length>0&&a[0]==PackageManager.PERMISSION_GRANTED&&talk!=null)startMic();else show("Sin permiso de micrófono. Puedes escribir.");}
        if(req==NOTIFY&&screen.equals("agenda")){agenda();show(notifications()?"Notificaciones activadas.":"Sin permiso de notificaciones, no podrás ver los avisos.");}
    }
    private void settings(){
        if(!admin){home();return;}
        page("admin","Configuración familiar","Solo configura cuentas gratuitas sin cobro por uso. Nunca compartas las claves. Las solicitudes de prueba pueden consumir cuota.");
        CheckBox allow=new CheckBox(this);allow.setText("Permitir consultas escritas por internet");allow.setTextSize(18);allow.setChecked(remote.accepted());panel.addView(allow);
        allow.setOnCheckedChangeListener((v,on)->{
            if(!on){remote.accepted(false);recent.clear();return;}
            new AlertDialog.Builder(this).setTitle("¿Permitir el envío de texto?").setMessage("Solo se enviará la consulta escrita y un contexto breve cuando corresponda. No escribas datos privados. Los servicios externos pueden procesar el texto. La grabación de voz no se envía.")
            .setNegativeButton("No",(a,b)->allow.setChecked(false)).setPositiveButton("Permitir",(a,b)->remote.accepted(true)).setOnCancelListener(x->allow.setChecked(false)).show();
        });
        int[] order=remote.order();
        for(int z=0;z<order.length;z++){
            final int pos=z;Remote.Profile p=remote.load(order[z]);LinearLayout row=box(panel);
            text(row,(z==0?"Principal":z==1?"Primer respaldo":"Segundo respaldo")+" · "+p.label(),20,true,INK);
            text(row,remote.status(p),17,false,INK);
            button(row,"Configurar proveedor",false,()->editProvider(p));
            if(z>0)button(row,"Subir prioridad",false,()->{remote.move(pos,-1);settings();});
            if(z<2)button(row,"Bajar prioridad",false,()->{remote.move(pos,1);settings();});
        }
        button(panel,"Configurar búsqueda web",false,()->editSearch());button(panel,"Cerrar configuración",false,()->home());
    }
    private void editProvider(Remote.Profile p){
        if(!admin){home();return;}
        page("admin-provider","Proveedor de conversación","Groq: plan Free. OpenRouter: solo modelos con terminación :free y sin complementos. No se admiten otras direcciones en esta APK de prueba.");
        text(panel,"Proveedor",16,true,INK);Spinner choice=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Vacío","Groq","OpenRouter"});choice.setAdapter(adapter);panel.addView(choice);
        int first=p.kind.equals("groq")?1:p.kind.equals("openrouter")?2:0;
        choice.setSelection(first);
        EditText model=field(panel,"Identificador del modelo",p.model,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,120);
        EditText address=field(panel,"Dirección HTTPS de la API",p.endpoint,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI,160);
        EditText key=field(panel,remote.vault.has(p.keyId())?"Nueva clave (dejar vacía para conservar)":"Clave del proveedor","",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD,500);
        CheckBox on=new CheckBox(this);on.setText("Activar este proveedor");on.setChecked(p.enabled);panel.addView(on);
        CheckBox verified=new CheckBox(this);verified.setText("Confirmé que esta cuenta usa un plan gratuito sin cobro automático");panel.addView(verified);
        CheckBox erase=new CheckBox(this);erase.setText("Borrar clave guardada");panel.addView(erase);
        choice.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            int last=first;
            @Override public void onNothingSelected(android.widget.AdapterView<?> a){}
            @Override public void onItemSelected(android.widget.AdapterView<?> parent,View view,int which,long id){
                if(which==last)return;last=which;address.setText(which==1?Remote.GROQ:which==2?Remote.ROUTER:"");model.setText(which==1?Remote.MODEL:"");key.setText("");
            }
        });
        Runnable save=()->{
            Remote.Profile next=profile(p.id,choice,model,address,on);String secret=key.getText().toString().trim();
            if(!next.kind.isEmpty()&&!next.valid()){toast("Revisa la dirección o el modelo admitido.");return;}
            boolean changed=!next.kind.equals(p.kind);boolean clear=erase.isChecked()||(changed&&secret.isEmpty());
            if(next.enabled && (!verified.isChecked()||clear||secret.isEmpty()&&!remote.vault.has(p.keyId()))){toast("Para activar, verifica el plan gratuito y agrega la clave correcta.");return;}
            try{remote.save(next,secret,clear);key.setText("");settings();}catch(Exception e){toast("Android no pudo proteger la clave. No se activó el proveedor.");}
        };
        button(panel,"Guardar configuración",true,save);
        button(panel,"Probar conexión guardada",false,()->{
            if(!verified.isChecked()){toast("Primero confirma que la cuenta guardada es gratuita.");return;}
            test(()->remote.probe(remote.load(p.id)));
        });
        button(panel,"Volver",false,()->settings());
    }
    private Remote.Profile profile(int id,Spinner c,EditText m,EditText a,CheckBox on){
        Remote.Profile p=new Remote.Profile(id);int k=c.getSelectedItemPosition();p.kind=k==1?"groq":k==2?"openrouter":"";
        p.model=m.getText().toString().trim();p.endpoint=a.getText().toString().trim().replaceFirst("/+$", "");p.enabled=k!=0&&on.isChecked();return p;
    }
    private void editSearch(){
        if(!admin){home();return;}
        page("admin-search","Búsqueda web","Tavily Researcher · búsqueda básica. Estado: "+remote.searchStatus()+". No actives cobro por uso.");
        EditText key=field(panel,remote.vault.has("tavily")?"Nueva clave (dejar vacía para conservar)":"Clave de Tavily","",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD,500);
        CheckBox on=new CheckBox(this);on.setText("Activar búsqueda web");on.setChecked(remote.searchEnabled());panel.addView(on);
        CheckBox ok=new CheckBox(this);ok.setText("Confirmé plan Researcher sin cobro por uso");panel.addView(ok);
        CheckBox clear=new CheckBox(this);clear.setText("Borrar clave guardada");panel.addView(clear);
        button(panel,"Guardar búsqueda",true,()->{
            String secret=key.getText().toString().trim();
            if(on.isChecked()&&(!ok.isChecked()||clear.isChecked()||secret.isEmpty()&&!remote.vault.has("tavily"))){toast("Verifica el plan gratuito y agrega la clave antes de activar.");return;}
            try{remote.searchSave(on.isChecked(),secret,clear.isChecked());key.setText("");settings();}catch(Exception e){toast("No se pudo proteger la clave de búsqueda.");}
        });
        button(panel,"Probar búsqueda guardada",false,()->{
            if(!ok.isChecked()){toast("Confirma el plan gratuito de la cuenta guardada.");return;}
            test(()->remote.search("Biblioteca Nacional de Chile sitio oficial",true).isEmpty()?"Sin resultados o falta la clave":"La búsqueda devolvió fuentes");
        });
        button(panel,"Volver",false,()->settings());
    }
    private interface Test { String go() throws Exception; }
    private void test(Test op){
        if(testing)return;if(!voice.online()){toast("No hay internet para hacer la prueba.");return;}
        testing=true;toast("Probando…");
        worker.submit(()->{
            String s;try{s=op.go();}catch(Remote.Failure e){s=e.display();}catch(Exception e){s="No se pudo comprobar esta conexión";}
            final String result=s;runOnUiThread(()->{testing=false;if(admin&&!isDestroyed())new AlertDialog.Builder(this).setTitle("Resultado de la prueba").setMessage(result).setPositiveButton("Cerrar",null).show();});
        });
    }
}
