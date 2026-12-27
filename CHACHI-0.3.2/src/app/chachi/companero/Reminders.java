package app.chachi.companero;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class Reminders extends BroadcastReceiver {
    static final String FIRE="app.chachi.companero.AVISO";
    static final String CHANNEL="compromisos";
    static final class Item implements AgendaText.Entry {
        final int id; final String text; final long at;
        Item(int i,String t,long a){id=i;text=t;at=a;}
        public String title(){return text;}
        public long time(){return at;}
    }
    static AtomicFile file(Context c) { return new AtomicFile(new File(c.getNoBackupFilesDir(),"agenda.json")); }
    static synchronized List<Item> load(Context c) throws Exception {
        ArrayList<Item> list=new ArrayList<>(); AtomicFile f=file(c);
        byte[] data; try { data=f.readFully(); } catch(java.io.FileNotFoundException e) {
            if(f.getBaseFile().exists() || new File(f.getBaseFile().getPath()+".bak").exists()) throw e; return list;
        }
        JSONArray a=new JSONArray(new String(data,StandardCharsets.UTF_8));
        for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);list.add(new Item(o.getInt("id"),o.getString("titulo"),o.getLong("fecha")));}
        list.sort(Comparator.comparingLong(x->x.at));return list;
    }
    static synchronized void save(Context c,List<Item> list) throws Exception {
        JSONArray a=new JSONArray(); for(Item x:list)a.put(new JSONObject().put("id",x.id).put("titulo",x.text).put("fecha",x.at));
        AtomicFile f=file(c); FileOutputStream stream=f.startWrite();
        try{stream.write(a.toString().getBytes(StandardCharsets.UTF_8));f.finishWrite(stream);}catch(IOException e){f.failWrite(stream);throw e;}
    }
    static AlarmManager alarms(Context c){return c.getSystemService(AlarmManager.class);}
    static PendingIntent pending(Context c,int id){
        return PendingIntent.getBroadcast(c,id,new Intent(c,Reminders.class).setAction(FIRE).putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static void cancel(Context c,int id){ alarms(c).cancel(pending(c,id));c.getSystemService(NotificationManager.class).cancel(id); }
    static boolean schedule(Context c, Item x){
        if(x.at<=System.currentTimeMillis())return false;
        AlarmManager a=alarms(c); PendingIntent p=pending(c,x.id);
        if(a.canScheduleExactAlarms())try{a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,x.at,p);return true;}catch(SecurityException ignored){}
        a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,x.at,p); return false;
    }
    static void restore(Context c){ try{for(Item x:load(c))schedule(c,x);}catch(Exception ignored){} }
    static void channel(Context c){
        NotificationChannel ch=new NotificationChannel(CHANNEL,"Recordatorios de CHACHI",NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Avisos de compromisos guardados en este teléfono");ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }
    @Override public void onReceive(Context c,Intent i){
        if(!FIRE.equals(i.getAction())){restore(c);return;}
        try{
            if(c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
            int id=i.getIntExtra("id",0);
            for(Item x:load(c)) if(x.id==id && x.at>0 && x.at<=System.currentTimeMillis()+5000){
                channel(c); PendingIntent open=PendingIntent.getActivity(c,1,new Intent(c,MainActivity.class).putExtra("agenda",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
                Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("CHACHI: tienes un compromiso").setContentText(x.text).setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).setContentIntent(open).build();
                c.getSystemService(NotificationManager.class).notify(id,n);return;
            }
        }catch(Exception ignored){}
    }
}
