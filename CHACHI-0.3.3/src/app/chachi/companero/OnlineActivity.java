package app.chachi.companero;

import android.app.*;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

/** Configuration only; conversation stays on CHACHI's main screen. */
public final class OnlineActivity extends Activity {
    private AiConfig config;
    private int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);config=new AiConfig(this);draw();}
    private void label(LinearLayout root,String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setPadding(0,dp(5),0,dp(7));root.addView(t);}
    private void button(LinearLayout root,String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(18);b.setMinHeight(dp(49));root.addView(b);b.setOnClickListener(v->r.run());}
    private void draw(){
        ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);scroll.addView(root);setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets s=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());root.setPadding(dp(16)+s.left,dp(8)+s.top,dp(12)+s.right,dp(8)+s.bottom);return in;});scroll.requestApplyInsets();
        label(root,"Ajustes de IA",29);label(root,"CHACHI resuelve primero en el teléfono. Solo pide autorización para preguntas públicas que requieren Internet.",17);
        button(root,config.paused()?"Reanudar IA autorizada":"Pausar toda la IA",()->{config.pause(!config.paused());draw();});
        for(AiConfig.Id id:AiConfig.Id.values()){
            label(root,id.name+(config.primary()==id?" · preferido":" · respaldo")+(config.enabled(id)?" · habilitado":" · deshabilitado"),20);
            button(root,(config.has(id)?"Cambiar clave · ":"Agregar clave · ")+id.name,()->keyDialog(id));
            button(root,(config.enabled(id)?"Deshabilitar · ":"Habilitar · ")+id.name,()->{
                if(config.enabled(id)){config.enable(id,false);draw();}else if(!config.has(id))keyDialog(id);else consent(id);
            });
            if(config.has(id))button(root,"Borrar clave · "+id.name,()->new AlertDialog.Builder(this).setMessage("¿Borrar la clave de este teléfono? No se revocará en el proveedor.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Borrar",(d,w)->{try{config.store(id,"");draw();}catch(Exception e){Toast.makeText(this,"No se pudo borrar la clave.",Toast.LENGTH_LONG).show();}}).show());
        }
        button(root,"Cambiar proveedor preferido",()->{config.prefer(config.primary()==AiConfig.Id.GROQ?AiConfig.Id.OPENROUTER:AiConfig.Id.GROQ);draw();});
        button(root,"Volver a CHACHI",this::finish);
    }
    private void consent(AiConfig.Id id){new AlertDialog.Builder(this).setTitle("¿Habilitar "+id.name+"?")
        .setMessage((id==AiConfig.Id.GROQ?"Confirma que esta clave pertenece a una cuenta Groq Free, sin Developer ni facturación. CHACHI no puede verificar el plan. ":"CHACHI usará solo el enrutador de modelos gratuitos, sin servicios de pago. ")+
            "Este proveedor solo podrá recibir una consulta pública que revises y autorices en la conversación.")
        .setNegativeButton("Cancelar",null).setPositiveButton("Confirmar y habilitar",(d,w)->{if(config.has(id)){config.enable(id,true);config.pause(false);}draw();}).show();}
    private void keyDialog(AiConfig.Id id){
        EditText field=new EditText(this);field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        field.setSaveEnabled(false);field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        field.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(200)});
        field.setHint("Pega la clave solo aquí");
        AlertDialog e=new AlertDialog.Builder(this).setTitle("Clave de "+id.name).setMessage("Se guarda cifrada en el teléfono. Guardarla no envía una consulta.")
            .setView(field).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).create();
        e.setOnShowListener(d->e.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String key=field.getText().toString().trim();
            if(!id.valid(key)){field.setError("La clave no tiene el formato esperado.");return;}
            try{config.store(id,key);e.dismiss();draw();consent(id);}catch(Exception problem){field.setError("No se pudo guardar de forma segura.");}
        }));e.setOnDismissListener(d->field.setText(""));e.show();
    }
}
