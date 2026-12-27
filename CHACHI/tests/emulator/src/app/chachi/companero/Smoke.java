package app.chachi.companero;

import android.app.Instrumentation;
import android.app.Activity;
import android.app.NotificationManager;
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
    @Override public void onStart(){
        Bundle done=new Bundle();
        try{
            android.content.Context c=getTargetContext();
            Activity activity=startActivitySync(new Intent(Intent.ACTION_MAIN).setClassName(c.getPackageName(),"app.chachi.companero.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(activity,"CHACHI",false);ui(activity,"Hablar",false);ui(activity,"Cuentos y entretenimiento",true);ui(activity,"Cuéntame un cuento",true);ui(activity,"El reloj del almacén",false);
            ui(activity,"Volver al inicio",true);ui(activity,"Conversar",true);
            runOnMainSync(()->editor(activity.getWindow().getDecorView()).setText("Cuéntame un chiste"));ui(activity,"Enviar mensaje",true);ui(activity,"abeja en el gimnasio",false);
            runOnMainSync(()->editor(activity.getWindow().getDecorView()).setText("¿Cuándo juega Chile?"));ui(activity,"Enviar mensaje",true);ui(activity,"sin conexión",false);
            ui(activity,"Volver al inicio",true);ui(activity,"Mis compromisos",true);ui(activity,"Todavía no hay compromisos",false);ui(activity,"Agregar compromiso",true);ui(activity,"Revisar antes de guardar",false);
            check(new Remote(c).load(0).model.equals(Remote.MODEL),"principal preparado pero sin credencial");check(!new Remote(c).available(),"no llama a proveedores sin configuración");
            Vault vault=new Vault(c);vault.put("smoke_local","valor-ficticio-sin-acceso");check(vault.get("smoke_local").equals("valor-ficticio-sin-acceso"),"credencial ficticia cifrada y recuperada");vault.put("smoke_local","");check(!vault.has("smoke_local"),"credencial ficticia eliminada");
            ArrayList<Reminders.Item> items=new ArrayList<>();Reminders.Item item=new Reminders.Item(765,"Cita ficticia",System.currentTimeMillis()+2100);items.add(item);
            Reminders.save(c,items);check(Reminders.load(c).get(0).text.equals("Cita ficticia"),"agenda guardada y releída");
            boolean exact=Reminders.schedule(c,item);String alarm="aviso pendiente de prueba exacta";
            if(exact){
                long until=android.os.SystemClock.elapsedRealtime()+15000;boolean notified=false;
                NotificationManager nm=c.getSystemService(NotificationManager.class);
                while(android.os.SystemClock.elapsedRealtime()<until&&!notified){for(android.service.notification.StatusBarNotification n:nm.getActiveNotifications())if(n.getId()==item.id)notified=true;if(!notified)Thread.sleep(250);}
                check(notified,"alarma real produjo notificación");alarm="alarma exacta y notificación observadas";
            }
            Reminders.cancel(c,item.id);Reminders.save(c,new ArrayList<>());
            done.putString("stream","\nAprobadas "+checks+" comprobaciones en Android "+android.os.Build.VERSION.RELEASE+"; "+alarm+".\n");finish(Activity.RESULT_OK,done);
        }catch(Throwable e){done.putString("stream","\nFALLO después de "+checks+" comprobaciones: "+e+"\n");finish(Activity.RESULT_CANCELED,done);}
    }
}
