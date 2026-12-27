package app.chachi.companero;

import android.app.Instrumentation;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import java.util.ArrayList;

public final class Smoke extends Instrumentation {
    private int checks;
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    private void check(boolean yes,String task){if(!yes)throw new AssertionError(task);checks++;}
    private boolean one(View v,String s,boolean press){
        if(v instanceof TextView && ((TextView)v).getText().toString().contains(s)){
            if(!press)return true;
            if(v instanceof Button){v.performClick();return true;}
        }
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)if(one(g.getChildAt(i),s,press))return true;}
        return false;
    }
    private EditText editor(View v){
        if(v instanceof EditText)return (EditText)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){EditText e=editor(g.getChildAt(i));if(e!=null)return e;}}
        return null;
    }
    private void ui(Activity a,String s,boolean tap){ final boolean[] yes={false};runOnMainSync(()->yes[0]=one(a.getWindow().getDecorView(),s,tap));check(yes[0],s); }
    private void send(Activity a,String text){
        runOnMainSync(()->{EditText e=editor(a.getWindow().getDecorView());e.setText(text);e.onEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);});
    }
    private void absent(Activity a,String text){final boolean[] found={false};runOnMainSync(()->found[0]=one(a.getWindow().getDecorView(),text,false));check(!found[0],"no visible: "+text);}
    private void speechResult(Activity a,String text){
        // Exercise what the app does with a recognition result, not Android acoustic recognition.
        runOnMainSync(()->{try{
            java.lang.reflect.Method m=a.getClass().getDeclaredMethod("answer",String.class,boolean.class);m.setAccessible(true);m.invoke(a,text,true);
        }catch(Exception x){throw new AssertionError(x);}});
    }
    @Override public void onStart(){
        Bundle done=new Bundle();
        try{
            android.content.Context c=getTargetContext();
            check(c.checkSelfPermission(android.Manifest.permission.INTERNET)==android.content.pm.PackageManager.PERMISSION_GRANTED,"permiso de la ruta IA optativa");
            check(!c.getSharedPreferences("conversacion_online",0).getBoolean("online_groq_enabled",false),"IA apagada por defecto");
            check(Reminders.load(c).isEmpty(),"usa solo datos de prueba y una instalación limpia");
            Activity activity=startActivitySync(new Intent(Intent.ACTION_MAIN).setClassName(c.getPackageName(),"app.chachi.companero.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(activity,"CHACHI",false);ui(activity,"Hablar",false);ui(activity,"AGENDA Y NOTAS",false);
            absent(activity,"Cuentos y entretenimiento");absent(activity,"Buscar en internet");absent(activity,"Planificar");
            send(activity,"Hola");ui(activity,"¿Cómo estás?",false);send(activity,"Bien, gracias");ui(activity,"Me alegra",false);
            speechResult(activity,"Es un bonito día");ui(activity,"¿Has salido a disfrutarlo?",false);absent(activity,"Te escuché:");
            speechResult(activity,"Cuéntame un cuento");ui(activity,"El reloj del almacén",false);
            speechResult(activity,"Cuéntame un chiste");ui(activity,"abeja en el gimnasio",false);
            long before=System.currentTimeMillis();
            speechResult(activity,"Voy a comprar pan, cigarros, fideos y azúcar. Recuérdame en media hora");
            ui(activity,"Compras: pan, cigarros, fideos, azúcar",false);ui(activity,"¿Lo guardo?",false);
            check(Reminders.load(c).isEmpty(),"aún no hay escritura de agenda");speechResult(activity,"Sí");
            Reminders.Item purchase=Reminders.load(c).get(0);
            check(purchase.at>=before+1_800_000&&purchase.at<=System.currentTimeMillis()+1_800_000,"30 minutos en almacenamiento real");
            check(purchase.text.equals("Compras: pan, cigarros, fideos, azúcar"),"lista real con cuatro productos");
            send(activity,"¿Qué compromisos tengo hoy?");ui(activity,"Compras: pan, cigarros, fideos, azúcar",false);
            speechResult(activity,"Mañana tengo control médico");ui(activity,"¿A qué hora tienes el control?",false);
            check(Reminders.load(c).size()==1,"no guarda sin hora");
            speechResult(activity,"a las diez de la mañana");ui(activity,"¿Lo guardo?",false);speechResult(activity,"No");
            check(Reminders.load(c).size()==1,"cancelar no guarda otra cita");
            send(activity,"¿Cuándo juega Chile?");ui(activity,"No puedo comprobar eso",false);
            ui(activity,"AGENDA Y NOTAS",true);ui(activity,"Agregar nota o lista de compras",true);
            runOnMainSync(()->editor(activity.getWindow().getDecorView()).setText("Nota ficticia"));
            ui(activity,"Revisar antes de guardar",false);
            ui(activity,"Volver a Agenda y notas",true);
            ui(activity,"Volver a la conversación",true);
            speechResult(activity,"Agrega zanahorias a la lista de compras");ui(activity,"Voy a guardar en compras",false);
            check(Reminders.load(c).size()==1,"compra requiere confirmar");
            speechResult(activity,"Sí");check(Reminders.load(c).stream().anyMatch(x->x.at==0&&x.text.equals("Compras: zanahorias")),"zanahorias persistidas sin fecha");
            speechResult(activity,"Quiero ver mi lista de compras");ui(activity,"Compras: zanahorias",false);
            speechResult(activity,"Crea una nota: libreta amarilla");speechResult(activity,"Sí");
            speechResult(activity,"Muéstrame mis notas");ui(activity,"libreta amarilla",false);
            speechResult(activity,"Agéndame una cita mañana a las 15:30");ui(activity,"¿Lo guardo?",false);
            runOnMainSync(()->activity.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
            Thread.sleep(900);waitForIdleSync();
            check(activity.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE,"giro real a horizontal en Android");
            ui(activity,"¿Lo guardo?",false);speechResult(activity,"Sí");
            check(Reminders.load(c).stream().anyMatch(x->x.at>0&&x.text.equalsIgnoreCase("cita")),"la cita conserva el borrador tras girar");
            runOnMainSync(activity::finish);waitForIdleSync();
            Activity reopened=startActivitySync(new Intent(Intent.ACTION_MAIN).setClassName(c.getPackageName(),"app.chachi.companero.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(reopened,"AGENDA Y NOTAS",true);ui(reopened,"Compras: zanahorias",false);ui(reopened,"Cita",false);
            // Never run this fixture against existing user data: the test checks for an empty store above.
            for(Reminders.Item item:Reminders.load(c))if(item.at!=0)Reminders.cancel(c,item.id);
            Reminders.save(c,new ArrayList<>());
            done.putString("stream","\nAprobadas "+checks+" comprobaciones de interfaz y almacenamiento en Android "+android.os.Build.VERSION.RELEASE+" (transcripciones inyectadas; no prueba reconocimiento acústico, pitido, TTS ni entrega de alarmas).\n");finish(Activity.RESULT_OK,done);
        }catch(Throwable e){done.putString("stream","\nFALLO después de "+checks+" comprobaciones: "+e+"\n");finish(Activity.RESULT_CANCELED,done);}
    }
}
