package app.chachi.companero;

import java.util.Locale;
import java.util.Set;

final class TtsPolicy {
    private static final Set<String> LATAM=Set.of("US","CL","MX","AR","BO","CO","CR","CU","DO","EC","GT","HN","NI","PA","PE","PR","PY","SV","UY","VE","419");
    static int score(Locale locale,boolean network,boolean missing,boolean deviceDefault,int quality){
        if(locale==null||network||missing||!"es".equals(locale.getLanguage())||!LATAM.contains(locale.getCountry()))return -1;
        String region=locale.getCountry();
        return (region.equals("US")?3000:region.equals("CL")?2000:1000)+(deviceDefault?400:0)+Math.max(0,Math.min(quality,500))/5;
    }
}
