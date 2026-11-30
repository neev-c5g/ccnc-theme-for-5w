package dev.neev.ccnc_media;

import java.util.Calendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class RouteClock {
    private static final Pattern TIME=Pattern.compile("(?:(AM|PM|오전|오후)\\s*)?(\\d{1,2})\\s*(?::|시)\\s*(\\d{1,2})분?\\s*(AM|PM|오전|오후)?",Pattern.CASE_INSENSITIVE);
    static String format(String raw,int minutes){
        String value=raw.trim();
        if(value.matches("[0-9]{4}"))value=value.substring(0,2)+":"+value.substring(2);
        Matcher m=TIME.matcher(value);
        if(m.matches()){
            int hour=Integer.parseInt(m.group(2)),minute=Integer.parseInt(m.group(3));
            String period=m.group(1)!=null?m.group(1):m.group(4);
            if(minute<60 && hour<24 && (period==null || hour>=1 && hour<=12)){
                if(period!=null)hour=hour%12+(period.equalsIgnoreCase("PM")||period.equals("오후")?12:0);
                return clock(hour,minute);
            }
        }
        if(minutes<0)return "";
        Calendar c=Calendar.getInstance();c.add(Calendar.MINUTE,minutes);
        return clock(c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE));
    }
    private static String clock(int h,int m){return String.format(Locale.US,"%d:%02d %s",h%12==0?12:h%12,m,h<12?"AM":"PM");}
}
