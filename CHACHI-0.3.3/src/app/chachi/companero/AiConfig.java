package app.chachi.companero;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;

final class AiConfig {
    enum Id {
        GROQ("Groq", "online_groq_032_key", "online_groq_enabled", new GroqProvider()),
        OPENROUTER("OpenRouter Free", "online_openrouter_033_key", "online_openrouter_enabled", new OpenRouterProvider());
        final String name,keyPref,flag;
        final ChatProvider provider;
        Id(String n,String k,String f,ChatProvider p){name=n;keyPref=k;flag=f;provider=p;}
        boolean valid(String secret){return this==GROQ?PublicQuery.validKey(secret):OpenRouterProvider.validKey(secret);}
    }
    private final SharedPreferences prefs;
    private final Vault vault;
    AiConfig(Context context){prefs=context.getSharedPreferences("conversacion_online",Context.MODE_PRIVATE);vault=new Vault(context);}
    boolean has(Id id){return vault.has(id.keyPref);}
    boolean enabled(Id id){return has(id)&&prefs.getBoolean(id.flag,false)&&(id!=Id.GROQ||prefs.getBoolean("groq_free_confirmed_033",false));}
    void enable(Id id,boolean yes){SharedPreferences.Editor e=prefs.edit().putBoolean(id.flag,yes);
        if(id==Id.GROQ)e.putBoolean("groq_free_confirmed_033",yes);
        e.apply();}
    boolean paused(){return prefs.getBoolean("pause_all",false);}
    void pause(boolean pause){prefs.edit().putBoolean("pause_all",pause).apply();}
    void prefer(Id id){prefs.edit().putString("primary",id.name()).apply();}
    Id primary(){return "OPENROUTER".equals(prefs.getString("primary","GROQ"))?Id.OPENROUTER:Id.GROQ;}
    List<Id> allowed(){List<Id> ids=new ArrayList<>();if(paused())return ids;
        Id first=primary(), second=first==Id.GROQ?Id.OPENROUTER:Id.GROQ;
        if(enabled(first))ids.add(first);if(enabled(second))ids.add(second);return ids;}
    void store(Id id,String secret)throws Exception {vault.put(id.keyPref,secret);enable(id,false);}
    String key(Id id)throws Exception {return vault.get(id.keyPref);}
}
