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
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int BG=0xfff5f1e8, INK=0xff192e29, GREEN=0xff154a3e, PALE=0xffe0eade, WHITE=0xfffdfcf7, BROWN=0xff693f2e;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ArrayList<JSONObject> recent=new ArrayList<>();
    private LinearLayout panel, history;
    private ScrollView historyScroll;
    private final ArrayList<ChatLine> lines=new ArrayList<>();
    private Dialogue dialogue;
    private TextView answer;
    private Button talk;
    private EditText input;
    private Remote remote;
    private Voice voice;
    private String screen="", providerNotice="";
    private int turn=0;
    private boolean busy, admin, testing;
    private static final int MIC=10, ADMIN=11, NOTIFY=12;

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved); remote=new Remote(this); voice=new Voice(this);dialogue=new Dialogue(java.time.ZoneId.systemDefault());
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        Reminders.channel(this); Reminders.restore(this);
        if(getIntent().getBooleanExtra("agenda",false)) agenda(); else home();
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(i.getBooleanExtra("agenda",false))agenda();}
    @Override protected void onStop(){
        super.onStop(); if(voice!=null){voice.cancel();voice.quiet();}
        turn++;busy=false;recent.clear();lines.clear();dialogue.clear();
        if(screen.equals("home")&&history!=null){history.removeAllViews();status("");if(talk!=null)talk.setText("Hablar");}
        boolean wasAdmin=admin;admin=false;
        if(wasAdmin && screen.startsWith("admin"))home();
    }
    @Override protected void onDestroy(){voice.dispose();worker.shutdownNow();super.onDestroy();}
    @Override public void onBackPressed(){if(screen.equals("editar"))agenda();else if(!screen.equals("home"))home();else super.onBackPressed();}
    private int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+0.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private void page(String id,String title,String info){
        if(!id.equals(screen)){turn++;busy=false;voice.cancel();voice.quiet();if(!id.equals("home"))dialogue.drop();}
        if(!id.startsWith("admin"))admin=false;
        screen=id; answer=null;talk=null;input=null;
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
    private void output(String initial){answer=text(box(panel),initial,21,false,INK);answer.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);}
    private void show(String value){if(answer!=null)answer.setText(value);}
    private void say(String value){show(value);voice.speak(value);}
    private void home(){
        page("home","CHACHI","");
        // The history scrolls above the fixed composer; no activity-selection menu.
        panel.removeAllViews();
        ((ScrollView)panel.getParent()).removeView(panel);
        LinearLayout wrapper=new LinearLayout(this);wrapper.setOrientation(LinearLayout.VERTICAL);wrapper.setBackgroundColor(BG);
        wrapper.setOnApplyWindowInsetsListener((v,in)->{
            android.graphics.Insets safe=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            wrapper.setPadding(dp(16)+safe.left,dp(8)+safe.top,dp(16)+safe.right,dp(8)+safe.bottom);return in;
        });
        setContentView(wrapper);wrapper.requestApplyInsets();
        text(wrapper,"CHACHI",32,true,INK);
        historyScroll=new ScrollView(this);historyScroll.setFillViewport(true);
        wrapper.addView(historyScroll,new LinearLayout.LayoutParams(-1,0,1));
        history=new LinearLayout(this);history.setOrientation(LinearLayout.VERTICAL);historyScroll.addView(history);
        for(ChatLine c:lines)addLine(c);
        if(lines.isEmpty())text(history,"Hola, qué gusto acompañarte.",22,false,INK);
        answer=text(wrapper,"",16,false,GREEN);answer.setVisibility(View.GONE);answer.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        input=new EditText(this);input.setTextColor(INK);input.setTextSize(21);input.setHint("Escribe aquí y pulsa Enviar ↵");
        input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setSaveEnabled(false);input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(480)});
        input.setMinHeight(dp(52));input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        wrapper.addView(input,new LinearLayout.LayoutParams(-1,-2));
        EditText editor=input;
        editor.setOnEditorActionListener((v,id,event)->{
            if(id==android.view.inputmethod.EditorInfo.IME_ACTION_SEND || event!=null&&event.getKeyCode()==android.view.KeyEvent.KEYCODE_ENTER&&event.getAction()==android.view.KeyEvent.ACTION_DOWN){send(editor);return true;}
            return false;
        });
        talk=button(wrapper,"Hablar",true,()->microphone());
        button(wrapper,"AGENDA Y NOTAS",false,()->agenda());
        wrapper.setFocusableInTouchMode(true);wrapper.requestFocus();
        historyScroll.post(()->{if(screen.equals("home"))historyScroll.fullScroll(View.FOCUS_DOWN);});
    }
    private static final class ChatLine {
        final String label,text;final List<Remote.Source> sources;
        ChatLine(String label,String text,List<Remote.Source> sources){this.label=label;this.text=text;this.sources=sources;}
    }
    private void status(String message){
        show(message);if(answer!=null&&screen.equals("home"))answer.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE);
    }
    private void record(String label,String value,List<Remote.Source> sources){
        ChatLine c=new ChatLine(label,value,sources);lines.add(c);boolean trim=lines.size()>8;if(trim)lines.remove(0);
        if(!screen.equals("home")||history==null)return;
        if(trim&&history.getChildCount()>0)history.removeViewAt(0);
        addLine(c);ScrollView scroll=historyScroll;scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
    }
    private void addLine(ChatLine c){
        LinearLayout card=box(history);text(card,c.label,16,true,GREEN);TextView reply=text(card,c.text,22,false,INK);
        if(c.label.startsWith("CHACHI"))reply.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        if(c.sources!=null&&!c.sources.isEmpty()){
            text(card,"Fuentes consultadas",17,true,INK);
            for(Remote.Source source:c.sources)text(card,source.title+(source.date.isEmpty()?" · fecha no informada":" · "+source.date)+"\n"+source.link,15,false,INK).setTextIsSelectable(true);
        }
    }
    private void reply(String message){reply("CHACHI",message,null);}
    private void reply(String label,String message,List<Remote.Source> sources){status("");record(label,message,sources);voice.speak(message);}
    private void send(EditText editor){
        if(busy){toast("Ya estoy respondiendo.");return;}
        String s=editor.getText().toString().trim();if(s.isEmpty())return;
        editor.setText("");((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(editor.getWindowToken(),0);
        answer(s,false);
    }
    private void microphone(){
        if(busy){toast("Espera a que termine la respuesta.");return;}
        if(voice.listening()){voice.stop();return;}
        if(!voice.airplane()){status("Para proteger la voz, activa el modo avión y apaga el Wi-Fi. Con internet puedes escribir.");return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);return;}
        startMic();
    }
    private void startMic(){
        voice.listen(message->{status(message);if(talk!=null)talk.setText(voice.listening()?"Detener escucha":"Hablar");}, spoken->{
            if(talk!=null)talk.setText("Hablar");answer(spoken,true);
        });
        if(voice.listening()&&talk!=null){talk.setText("Detener escucha");status("Preparando el micrófono…");}
    }
    private void answer(String inputText,boolean spoken){
        if(busy||!screen.equals("home"))return;
        if(!spoken&&voice.listening()){voice.cancel();if(talk!=null)talk.setText("Hablar");}
        record("Tú",inputText,null);
        boolean online=!spoken&&voice.online();
        boolean provider=online&&remote.available();
        Dialogue.Reply d=dialogue.accept(inputText,System.currentTimeMillis(),provider);
        switch(d.kind){
            case OPEN:agenda();return;
            case SAY:reply(d.text);return;
            case AGENDA:
                List<Reminders.Item> items=readAgenda();if(items!=null)reply(AgendaText.summary(items,d.text,System.currentTimeMillis(),java.time.ZoneId.systemDefault()));return;
            case SAVE:reply(persistItem(null,d.text,d.at));return;
            default:break;
        }
        boolean search=d.kind==Dialogue.Kind.SEARCH;
        if(!online){reply(Dialogue.offline(d.kind));return;}
        if(!Local.canSend(inputText)||Dialogue.privateIntent(inputText)){reply("No envié ese texto porque podría contener datos privados.");return;}
        if(!remote.accepted() || (search?!remote.searchEnabled():!provider)){
            reply(search?"No tengo disponible la búsqueda por internet en este momento. Prefiero no inventar la respuesta.":"La conversación por internet no está disponible ahora. La agenda, los cuentos y las demás funciones del teléfono siguen disponibles.");return;
        }
        busy=true;final int ticket=++turn;
        status(search?"Buscando fuentes…":"Preparando la respuesta…");
        final JSONArray context=new JSONArray();for(JSONObject o:recent)context.put(o);
        worker.submit(()->{
            String message="";List<Remote.Source> got=null;
            try{
                if(search)got=remote.search(inputText,false);
                if(!search||(got!=null&&!got.isEmpty()&&provider))message=remote.respond(inputText,context,got);
            }catch(Exception ignored){}
            final String result=message;final List<Remote.Source> links=got;
            runOnUiThread(()->{
                if(isFinishing()||isDestroyed()||ticket!=turn)return;busy=false;
                if(result.isEmpty()||Dialogue.echoes(inputText,result)){
                    if(search&&links!=null&&!links.isEmpty())reply("CHACHI · Búsqueda","Encontré estos enlaces, pero no pude confirmar una respuesta con las fuentes disponibles.",links);
                    else reply(search?"No encontré información que pudiera verificar sobre eso.":"No pude completar la conversación por internet. Las funciones locales siguen disponibles.");
                    return;
                }
                reply(search?"CHACHI · Búsqueda":"CHACHI · En línea",result,links);
                if(!search&&!Local.privateText(result)&&!Dialogue.privateIntent(result))try{
                    recent.add(new JSONObject().put("role","user").put("content",inputText));
                    recent.add(new JSONObject().put("role","assistant").put("content",Remote.compact(result,700)));
                    while(recent.size()>4)recent.remove(0);
                }catch(Exception ignored){}
            });
        });
    }
    private List<Reminders.Item> readAgenda(){try{return Reminders.load(this);}catch(Exception e){toast("No pude leer la agenda. No se modificaron los datos.");return null;}}
    private String date(long ms){return dialogue.format(ms);}
    private String itemLabel(Reminders.Item x){return x.at==0?"Sin aviso programado":date(x.at)+(x.at<System.currentTimeMillis()?" · pasado":"");}
    private void agenda(){
        page("agenda","Agenda y notas","Se guardan en este teléfono y no se envían a la IA.");
        output("Hoy: "+date(System.currentTimeMillis()));
        button(panel,"Agregar cita o recordatorio",true,()->editAgenda(null,"",false));
        button(panel,"Agregar nota o lista de compras",false,()->editAgenda(null,"",true));
        List<Reminders.Item> list=readAgenda();
        if(list!=null){
            if(list.isEmpty())text(panel,"Todavía no hay citas ni notas guardadas.",19,false,INK);
            for(Reminders.Item x:list){
                LinearLayout line=box(panel);text(line,x.text,21,true,INK);text(line,itemLabel(x),18,false,INK);
                button(line,"Editar",false,()->editAgenda(x,x.text,x.at==0));
                button(line,"Eliminar",false,()->new AlertDialog.Builder(this).setTitle("¿Eliminar este elemento?").setMessage(x.text+" · "+itemLabel(x)).setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(a,b)->remove(x)).show());
            }
        }
        if(!notifications())button(panel,"Activar notificaciones",false,()->requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},NOTIFY));
        if(!Reminders.alarms(this).canScheduleExactAlarms())button(panel,"Permitir avisos a la hora exacta",false,()->{
            try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}catch(RuntimeException e){toast("Android no abrió el ajuste de alarmas.");}
        });
        button(panel,"Volver a la conversación",false,()->home());
        button(panel,"Configuración familiar",false,()->unlock());
    }
    @Override protected void onResume(){super.onResume();if(screen.equals("agenda")){Reminders.restore(this);agenda();}}
    private boolean notifications(){return checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED && getSystemService(NotificationManager.class).areNotificationsEnabled() && getSystemService(NotificationManager.class).getNotificationChannel(Reminders.CHANNEL).getImportance()!=NotificationManager.IMPORTANCE_NONE;}
    private void remove(Reminders.Item x){
        List<Reminders.Item> list=readAgenda();if(list==null)return;
        try{list.removeIf(y->y.id==x.id);Reminders.save(this,list);}catch(Exception e){toast("No se pudo eliminar el elemento.");return;}
        if(x.at!=0)try{Reminders.cancel(this,x.id);}catch(RuntimeException ignored){}
        agenda();show("Elemento eliminado.");
    }
    private void editAgenda(Reminders.Item old,String title,boolean note){
        page("editar",note?(old==null?"Nueva nota o lista":"Editar nota"):(old==null?"Nueva cita o recordatorio":"Editar cita o recordatorio"),note?"Para una lista, puedes empezar por «Compras:».":"Puedes anotar una cita, control médico, reunión, cumpleaños, onomástico o cualquier fecha importante.");
        final Calendar when=Calendar.getInstance();when.setTimeInMillis(old==null||old.at==0?System.currentTimeMillis()+3600000:old.at);when.set(Calendar.SECOND,0);when.set(Calendar.MILLISECOND,0);
        EditText name=field(panel,note?"Escribe tu nota o lista":"Nombre del compromiso",title,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|InputType.TYPE_TEXT_FLAG_MULTI_LINE,240);
        if(!note){
            TextView stamp=text(panel,date(when.getTimeInMillis()),23,true,INK);
            button(panel,"Elegir fecha",false,()->new DatePickerDialog(this,(view,y,m,d)->{when.set(y,m,d);stamp.setText(date(when.getTimeInMillis()));},when.get(Calendar.YEAR),when.get(Calendar.MONTH),when.get(Calendar.DAY_OF_MONTH)).show());
            button(panel,"Elegir hora",false,()->new TimePickerDialog(this,(view,h,m)->{when.set(Calendar.HOUR_OF_DAY,h);when.set(Calendar.MINUTE,m);stamp.setText(date(when.getTimeInMillis()));},when.get(Calendar.HOUR_OF_DAY),when.get(Calendar.MINUTE),true).show());
        }
        button(panel,"Revisar antes de guardar",true,()->{
            final String entry=name.getText().toString().trim();final long at=note?0:when.getTimeInMillis();
            if(entry.isEmpty()){toast("Escribe lo que quieres guardar.");return;}
            if(!note&&at<=System.currentTimeMillis()){toast("Elige una fecha y hora futuras.");return;}
            String confirm=note?entry+". ¿Quieres guardar la nota?":entry+", "+date(at)+". ¿Quieres guardarlo?";
            voice.speak(confirm);
            new AlertDialog.Builder(this).setTitle("Confirmar antes de guardar").setMessage(confirm).setNegativeButton("Volver",null).setPositiveButton("Guardar",(a,b)->{
                String result=persistItem(old,entry,at);agenda();say(result);
            }).show();
        });
        button(panel,"Volver a Agenda y notas",false,()->agenda());
    }
    private String persistItem(Reminders.Item old,String title,long at){
        if(at!=0&&at<=System.currentTimeMillis())return "Esa hora ya pasó. No guardé nada.";
        List<Reminders.Item> list=readAgenda();if(list==null)return "No pude leer la agenda. No guardé nada.";
        int id=1;for(Reminders.Item x:list)id=Math.max(id,x.id+1);
        if(old!=null){id=old.id;list.removeIf(x->x.id==old.id);}
        Reminders.Item item=new Reminders.Item(id,title,at);list.add(item);
        try{Reminders.save(this,list);}catch(Exception e){return "No pude guardar el elemento. Intenta otra vez.";}
        if(at==0)return "Guardé la nota o lista en este teléfono, sin aviso programado.";
        try{
            Reminders.cancel(this,item.id);boolean exact=Reminders.schedule(this,item);
            return !notifications()?"Guardado. Para que aparezca el aviso, activa las notificaciones en Agenda y notas.":exact?"Guardado. El aviso quedó programado.":"Guardado. El aviso puede retrasarse; Android aún no permite avisos a la hora exacta.";
        }catch(RuntimeException e){return "Guardé el compromiso, pero Android no pudo programar el aviso.";}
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
        if(req==MIC){if(a.length>0&&a[0]==PackageManager.PERMISSION_GRANTED&&talk!=null)startMic();else status("Sin permiso de micrófono. Puedes escribir.");}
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
