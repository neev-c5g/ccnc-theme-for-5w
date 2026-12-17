package kr.blackr.split.stock;

import android.os.Bundle;
import android.os.SystemClock;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/** Latest stock split widget data per kind (weather, calendar, …), pushed by the split hook. App process. */
public final class StockStatusStore {
    public interface Listener { void changed(String kind); }
    private static final Map<String,Bundle> data=new HashMap<String,Bundle>();
    private static final Map<String,Long> at=new HashMap<String,Long>();
    private static final CopyOnWriteArrayList<Listener> listeners=new CopyOnWriteArrayList<Listener>();
    private StockStatusStore(){}
    public static void post(String kind,Bundle value){
        if(kind==null || value==null || kind.length()>30)return;
        synchronized(StockStatusStore.class){data.put(kind,value);at.put(kind,SystemClock.elapsedRealtime());}
        for(Listener l:listeners)try{l.changed(kind);}catch(RuntimeException ignored){}
    }
    /** Page key of the built-in page that draws this kind. */
    public static String pageKey(String kind){
        String cls;
        switch(kind==null?"":kind){
            case "weather":cls="Weather";break;case "calendar":cls="Calendar";break;
            case "ev":cls="Ev";break;case "frame":cls="Frame";break;case "power":cls="Power";break;case "seat":cls="Seat";break;case "sports":cls="Sports";break;default:return null;
        }
        return "kr.blackr.customsplit/kr.blackr.split.stock.Stock"+cls+"WidgetService#stock_"+kind;
    }
    public static synchronized Bundle get(String kind){return data.get(kind);}
    public static synchronized long age(String kind){Long t=at.get(kind);return t==null?-1:SystemClock.elapsedRealtime()-t;}
    public static void listen(Listener l){if(l!=null)listeners.addIfAbsent(l);}
    public static void unlisten(Listener l){listeners.remove(l);}
}
