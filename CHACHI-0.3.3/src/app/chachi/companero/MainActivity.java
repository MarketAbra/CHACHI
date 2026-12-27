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
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public final class MainActivity extends Activity {
    private static final int BG=0xfff5f1e8, INK=0xff192e29, GREEN=0xff154a3e, PALE=0xffe0eade, WHITE=0xfffdfcf7, BROWN=0xff693f2e;
    private LinearLayout panel, history;
    private ScrollView historyScroll;
    private final ArrayList<ChatLine> lines=new ArrayList<>();
    private Dialogue dialogue;
    private TextView answer;
    private Button talk;
    private EditText input;
    private Voice voice;
    private AiConfig ai;
    private OnlineAssistant online;
    private volatile boolean visible;
    private boolean openingAISettings;
    private String lastExternal="";
    private Button replayExternal;
    private String screen="";
    private boolean admin, requestingAdmin;
    private long voiceNotice;
    private static final int MIC=10, ADMIN=11, NOTIFY=12;

    private static final class RotationState {
        final ArrayList<ChatLine> lines; final Dialogue dialogue; final String input; final boolean interrupted;
        RotationState(ArrayList<ChatLine> l,Dialogue d,String i,boolean m){lines=l;dialogue=d;input=i;interrupted=m;}
    }
    private boolean micPausedForRotation;
    @Override public Object onRetainNonConfigurationInstance(){
        if(!screen.equals("home"))return null;
        return new RotationState(new ArrayList<>(lines),dialogue,input==null?"":input.getText().toString(),micPausedForRotation||voice.listening());
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved); ai=new AiConfig(this);online=new OnlineAssistant(this,ai);voice=new Voice(this,()->visible);dialogue=new Dialogue(java.time.ZoneId.systemDefault());
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        Reminders.channel(this); Reminders.restore(this);
        Object retained=getLastNonConfigurationInstance();
        if(retained instanceof RotationState){RotationState r=(RotationState)retained;dialogue=r.dialogue;lines.addAll(r.lines);home();
            input.setText(r.input);if(r.interrupted)status("Escucha pausada al girar. Pulsa Hablar para continuar.");
        }else if(getIntent().getBooleanExtra("agenda",false)) agenda(); else home();
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(i.getBooleanExtra("agenda",false))agenda();}
    @Override protected void onStart(){super.onStart();visible=true;}
    @Override protected void onStop(){
        super.onStop(); visible=false;online.cancel();voiceNotice++;
        boolean rotating=isChangingConfigurations()&&screen.equals("home");
        if(rotating&&voice!=null)micPausedForRotation|=voice.listening();
        if(voice!=null){voice.cancel();voice.quiet();}
        if(rotating||openingAISettings)return;
        lastExternal="";if(replayExternal!=null)replayExternal.setVisibility(View.GONE);
        lines.clear();dialogue.clear();
        if(screen.equals("home")&&history!=null){history.removeAllViews();status("");if(talk!=null)talk.setText("Hablar");}
        boolean wasAdmin=admin;admin=false;
        if(wasAdmin && screen.startsWith("admin"))home();
    }
    @Override protected void onDestroy(){online.cancel();voice.dispose();super.onDestroy();}
    @Override public void onBackPressed(){if(screen.equals("editar"))agenda();else if(!screen.equals("home"))home();else super.onBackPressed();}
    private int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+0.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private void page(String id,String title,String info){
        if(!id.equals(screen)){online.cancel();voiceNotice++;voice.cancel();voice.quiet();if(!id.equals("home"))dialogue.drop();}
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
    private void readAloud(String value){
        final String origin=screen;final long id=++voiceNotice;
        voice.speak(value,message->{if(!screen.equals(origin)||id!=voiceNotice)return;
            if(origin.equals("home")){status(message);}else if(!message.isEmpty()&&!message.startsWith("Preparando")){toast(message);}
        });
    }
    private void say(String value){show(value);readAloud(value);}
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
        input.setMinHeight(dp(52));input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        wrapper.addView(input,new LinearLayout.LayoutParams(-1,-2));
        EditText editor=input;
        editor.setOnEditorActionListener((v,id,event)->{
            if(id==android.view.inputmethod.EditorInfo.IME_ACTION_SEND || event!=null&&event.getKeyCode()==android.view.KeyEvent.KEYCODE_ENTER&&event.getAction()==android.view.KeyEvent.ACTION_DOWN){send(editor);return true;}
            return false;
        });
        talk=button(wrapper,"Hablar",true,()->microphone());
        button(wrapper,"AGENDA Y NOTAS",false,()->agenda());
        replayExternal=button(wrapper,"Leer respuesta de IA sin conexión",false,()->{if(!lastExternal.isEmpty())readAloud(lastExternal);});
        replayExternal.setVisibility(lastExternal.isEmpty()?View.GONE:View.VISIBLE);
        button(wrapper,"Ajustes de IA",false,()->{openingAISettings=true;startActivity(new Intent(this,OnlineActivity.class));});
        wrapper.setFocusableInTouchMode(true);wrapper.requestFocus();
        historyScroll.post(()->{if(screen.equals("home"))historyScroll.fullScroll(View.FOCUS_DOWN);});
    }
    private static final class ChatLine {
        final String label,text;
        ChatLine(String label,String text){this.label=label;this.text=text;}
    }
    private void status(String message){
        show(message);if(answer!=null&&screen.equals("home"))answer.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE);
    }
    private void record(String label,String value){
        ChatLine c=new ChatLine(label,value);lines.add(c);boolean trim=lines.size()>8;if(trim)lines.remove(0);
        if(!screen.equals("home")||history==null)return;
        if(trim&&history.getChildCount()>0)history.removeViewAt(0);
        addLine(c);ScrollView scroll=historyScroll;scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
    }
    private void addLine(ChatLine c){
        LinearLayout card=box(history);text(card,c.label,16,true,GREEN);TextView reply=text(card,c.text,22,false,INK);
        if(c.label.startsWith("CHACHI"))reply.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    }
    private void reply(String message){status("");record("CHACHI",message);readAloud(message);}
    private void send(EditText editor){
        String s=editor.getText().toString().trim();if(s.isEmpty())return;
        editor.setText("");((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(editor.getWindowToken(),0);
        answer(s,false);
    }
    private void microphone(){
        if(voice.listening()){voice.stop();return;}
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);return;}
        startMic();
    }
    private void startMic(){
        voiceNotice++;voice.listen(message->{status(message);if(talk!=null)talk.setText(voice.listening()?"Detener escucha":"Hablar");}, spoken->{
            if(talk!=null)talk.setText("Hablar");answer(spoken,true);
        });
        if(voice.listening()&&talk!=null){talk.setText("Detener escucha");status("Preparando el micrófono…");}
    }
    private void answer(String inputText,boolean spoken){
        if(!screen.equals("home"))return;
        if(!spoken&&voice.listening()){voice.cancel();if(talk!=null)talk.setText("Hablar");}
        online.cancel();
        record("Tú",inputText);
        List<AiConfig.Id> candidates=ai.allowed();
        ChachiController.Decision decision=ChachiController.decide(dialogue,inputText,System.currentTimeMillis(),!candidates.isEmpty()&&online.connected());
        Dialogue.Reply d=decision.reply;
        if(decision.route==ChachiController.Route.OFFER_PUBLIC_SEND){
            List<Reminders.Item> saved=readAgenda();
            if(saved==null){reply("No pude verificar tus datos locales. Por privacidad, no se envió nada.");return;}
            if(AgendaText.overlapsPrivate(inputText,saved)){reply("Ese texto coincide con información guardada en este teléfono. CHACHI no lo enviará.");return;}
            offerExternal(inputText,candidates);return;
        }
        if(decision.route==ChachiController.Route.PRIVATE_UNAVAILABLE){reply("No encontré esa información en CHACHI. No la envié fuera del teléfono.");return;}
        switch(d.kind){
            case OPEN:agenda();return;
            case SAY:reply(d.text);return;
            case AGENDA:
                List<Reminders.Item> items=readAgenda();if(items!=null)reply(AgendaText.summary(items,d.text,System.currentTimeMillis(),java.time.ZoneId.systemDefault()));return;
            case SAVE:reply(persistItem(null,d.text,d.at));return;
            default:break;
        }
        reply(candidates.isEmpty()?Dialogue.offline(d.kind):"Sin conexión para esta consulta. La agenda, las notas y las compras siguen disponibles en el teléfono.");
    }
    private void offerExternal(String exact,List<AiConfig.Id> consent){
        String route=consent.get(0).name+(consent.size()>1?"; si falla de forma recuperable, "+consent.get(1).name:"");
        new AlertDialog.Builder(this).setTitle("¿Consultar por Internet?").setMessage(exact+"\n\nProveedor: "+route+". Solo se enviará este texto público. No autorices datos personales.")
            .setNegativeButton("No enviar",(d,w)->reply("No envié nada. Podemos seguir usando CHACHI local."))
            .setPositiveButton("Autorizar consulta",(d,w)->{
                if(!visible||!screen.equals("home"))return;
                status("Preparando consulta pública…");online.send(exact,consent,this::status,value->{
                    if(!visible||!screen.equals("home"))return;
                    lastExternal=value;if(replayExternal!=null)replayExternal.setVisibility(View.VISIBLE);reply(value);
                },error->{if(visible&&screen.equals("home"))localAfterExternalFailure(exact,error);});
            }).show();
    }
    private void localAfterExternalFailure(String exact,String error){
        Dialogue.Reply fallback=dialogue.accept(exact,System.currentTimeMillis(),false);
        reply(error+(fallback.kind==Dialogue.Kind.SAY?" "+fallback.text:""));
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
    @Override protected void onResume(){super.onResume();openingAISettings=false;if(screen.equals("agenda")){Reminders.restore(this);agenda();}}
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
            readAloud(confirm);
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
        if(at==0)return AgendaText.shoppingTitle(title)?"Guardé los productos en tu lista de compras del teléfono.":"Guardé la nota en este teléfono, sin aviso programado.";
        try{
            Reminders.cancel(this,item.id);boolean exact=Reminders.schedule(this,item);
            return !notifications()?"Guardado. Para que aparezca el aviso, activa las notificaciones en Agenda y notas.":exact?"Guardado. El aviso quedó programado.":"Guardado. El aviso puede retrasarse; Android aún no permite avisos a la hora exacta.";
        }catch(RuntimeException e){return "Guardé el compromiso, pero Android no pudo programar el aviso.";}
    }
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    private void unlock(){
        KeyguardManager lock=getSystemService(KeyguardManager.class);
        if(lock==null||!lock.isDeviceSecure()){
            new AlertDialog.Builder(this).setTitle("Este teléfono no tiene bloqueo seguro")
                .setMessage("Para abrir solo la Configuración familiar, configura un PIN, patrón o contraseña en Ajustes de Android, en Seguridad o Pantalla de bloqueo. Conversación, agenda, notas y compras no necesitan ese bloqueo.")
                .setPositiveButton("Entendido",null).show();return;
        }
        try{
            Intent i=lock.createConfirmDeviceCredentialIntent("Configuración familiar","Desbloquea este teléfono. CHACHI no recibe tu PIN ni tu patrón.");
            if(i==null){toast("Android no pudo abrir el desbloqueo de este teléfono. Puedes seguir usando CHACHI.");return;}
            requestingAdmin=true;startActivityForResult(i,ADMIN);
        }catch(RuntimeException e){requestingAdmin=false;toast("No se pudo abrir el desbloqueo. Puedes seguir usando CHACHI.");}
    }
    @Override protected void onActivityResult(int req,int code,Intent data){
        super.onActivityResult(req,code,data);
        if(req==ADMIN&&requestingAdmin){requestingAdmin=false;if(code==RESULT_OK&&screen.equals("agenda")){admin=true;settings();}}
    }
    @Override public void onRequestPermissionsResult(int req,String[] p,int[] a){
        super.onRequestPermissionsResult(req,p,a);
        if(req==MIC){if(a.length>0&&a[0]==PackageManager.PERMISSION_GRANTED&&talk!=null)startMic();else status("Sin permiso de micrófono. Puedes escribir.");}
        if(req==NOTIFY&&screen.equals("agenda")){agenda();show(notifications()?"Notificaciones activadas.":"Sin permiso de notificaciones, no podrás ver los avisos.");}
    }
    private void settings(){
        if(!admin){home();return;}
        page("admin","Configuración familiar","La agenda y las notas permanecen en el teléfono. La función con IA se controla por separado desde Conversar con IA.");
        button(panel,"Volver a Agenda y notas",false,()->agenda());
    }
}
