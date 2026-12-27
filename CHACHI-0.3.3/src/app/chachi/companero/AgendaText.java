package app.chachi.companero;

import java.util.List;

final class AgendaText {
    interface Entry {String title();long time();}
    static boolean shoppingTitle(String s){return Local.words(s).matches("(?s)^(?:lista de )?compras?\\s*:.*");}
    /** Only deny a send; never return local titles to the online pipeline. */
    static boolean overlapsPrivate(String raw,List<? extends Entry> stored){
        String q=" "+Local.words(raw).replaceAll("[^\\p{L}\\p{N}]+"," ").trim()+" ";
        for(Entry entry:stored){
            String t=Local.words(entry.title()).replaceFirst("^(?:compras|nota|cita|control|reunion|recordatorio)\\s*:\\s*", "")
                .replaceAll("[^\\p{L}\\p{N}]+"," ").trim();
            if(t.isEmpty())continue;
            if(q.trim().equals(t))return true;
            String[] tokens=t.split(" ");
            if(tokens.length==2&&q.contains(" "+t+" "))return true;
            for(int i=0;i+2<tokens.length;i++)if(q.contains(" "+tokens[i]+" "+tokens[i+1]+" "+tokens[i+2]+" "))return true;
        }
        return false;
    }
    static String summary(List<? extends Entry> items,String filter,long now,java.time.ZoneId zone){
        java.time.LocalDate day=java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
        long from=now,to=Long.MAX_VALUE;
        boolean period=filter.matches(".*\\b(?:hoy|manana|esta semana)\\b.*");
        if(period){
            if(filter.contains("pasado manana"))day=day.plusDays(2);else if(filter.contains("manana"))day=day.plusDays(1);
            from=day.atStartOfDay(zone).toInstant().toEpochMilli();
            java.time.LocalDate end=filter.contains("esta semana")?day.with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY)):day.plusDays(1);
            to=end.atStartOfDay(zone).toInstant().toEpochMilli();
        }
        boolean remembered=Dialogue.memoQuery(filter);
        String subject=filter.replaceFirst("^.*?\\b(?:sobre|de) (.+)$", "$1");
        boolean matchSubject=remembered&&!subject.equals(filter)&&!subject.equals("mi");
        boolean notes=remembered||filter.matches(".*\\bnotas?\\b.*"), buy=filter.matches(".*\\bcompras?\\b.*");
        // Legacy records have titles, not a stored category. Match leading category labels only.
        String group=filter.matches(".*\\bcitas?\\b.*")?"citas?":filter.matches(".*\\bcumpleanos\\b.*")?"cumpleanos":filter.matches(".*\\bonomasticos?\\b.*")?"onomasticos?":filter.matches(".*\\bcontrol(?:es)?\\b.*")?"control(?:es)?":filter.matches(".*\\breunion(?:es)?\\b.*")?"reunion(?:es)?":"";
        boolean next=filter.matches(".*\\b(?:proxim[ao]s?|siguientes?)\\b.*");
        StringBuilder b=new StringBuilder();int count=0;
        java.util.List<Entry> ordered=new java.util.ArrayList<>(items);
        if(next)ordered.sort(java.util.Comparator.comparingLong(Entry::time));
        for(Entry x:ordered){
            String title=Local.words(x.title());
            if(buy&&!shoppingTitle(x.title())&&!title.matches("^(?:lista de compras|comprar)\\b.*")||!group.isEmpty()&&!title.matches("^(?:(?:tengo|agendar) )?(?:(?:un|una|el|la|mi) )?"+group+"\\b.*"))continue;
            if(notes&&(x.time()!=0||shoppingTitle(x.title())))continue;
            if(matchSubject&&!title.contains(subject))continue;
            if(x.time()==0){if(next||!(notes||buy)||period)continue;}else if(x.time()<from||x.time()>=to)continue;
            if(count++>=5)continue;
            b.append(x.title());if(x.time()!=0)b.append(", ").append(new Dialogue(zone).format(x.time()));b.append(". ");if(next)break;
        }
        return b.length()==0?"No encontré nada guardado para esa consulta.":b.toString().trim()+(count>5?" Hay más en Agenda y notas.":"");
    }
}
