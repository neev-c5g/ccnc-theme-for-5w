package kr.blackr.split.addons;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * An app built to the SDK shows up in the panel by itself (the user 2026-12-16): a provider seen
 * for the first time is switched on and put at the end of the widget order. Each provider is
 * enabled only once, so turning it off in the settings list stays off.
 */
public final class AddonAutoEnable {
    private AddonAutoEnable() {}
    static final String SEEN="addons-seen", AUTO="addon-auto-enable";
    private static long lastScan=-1;
    public static final String STOCK_PREFIX="kr.blackr.customsplit/kr.blackr.split.stock.";
    /** Once per page: the car sent data for this stock page, so put it on (unless the user turned it off before). */
    public static void enableOnce(SharedPreferences prefs,String key){
        if(prefs==null||key==null||!prefs.getBoolean(AUTO,true))return;
        synchronized(AddonAutoEnable.class){
            Set<String> seen=new HashSet<String>(prefs.getStringSet(SEEN,new HashSet<String>()));
            if(!seen.add(key))return;
            Set<String> enabled=new HashSet<String>(prefs.getStringSet("enabled",new HashSet<String>()));enabled.add(key);
            String saved=prefs.getString("order","");
            List<String> order=new ArrayList<String>(saved.isEmpty()?new ArrayList<String>():Arrays.asList(saved.split(",")));
            if(!order.contains(key))order.add(key);
            StringBuilder joined=new StringBuilder();
            for(String id:order){if(id.isEmpty())continue;if(joined.length()>0)joined.append(',');joined.append(id);}
            prefs.edit().putStringSet(SEEN,seen).putStringSet("enabled",enabled).putString("order",joined.toString()).apply();
        }
    }

    public static void ensure(Context context,SharedPreferences prefs){
        if(context==null||prefs==null||!prefs.getBoolean(AUTO,true))return;
        long now=SystemClock.elapsedRealtime();
        synchronized(AddonAutoEnable.class){if(lastScan>=0&&now-lastScan<5000)return;lastScan=now;}
        List<AddonDiscovery.Addon> found;
        try{found=AddonDiscovery.find(context);}catch(RuntimeException e){return;}
        Set<String> seen=new HashSet<String>(prefs.getStringSet(SEEN,new HashSet<String>()));
        if(!prefs.contains(SEEN)){
            // First run after this update: providers installed earlier keep the user's choice.
            for(AddonDiscovery.Addon addon:found)seen.add(addon.key());
            prefs.edit().putStringSet(SEEN,seen).apply();
            return;
        }
        Set<String> enabled=new HashSet<String>(prefs.getStringSet("enabled",new HashSet<String>()));
        String saved=prefs.getString("order","");
        List<String> order=new ArrayList<String>(saved.isEmpty()?new ArrayList<String>():Arrays.asList(saved.split(",")));
        boolean changed=false;
        for(AddonDiscovery.Addon addon:found){
            String key=addon.key();
            // Built-in stock pages (weather, calendar, …) switch on when the car first sends their data.
            if(key.startsWith(STOCK_PREFIX))continue;
            if(!seen.add(key))continue;
            changed=true;enabled.add(key);
            if(!order.contains(key))order.add(key);
        }
        if(!changed)return;
        StringBuilder joined=new StringBuilder();
        for(String id:order){if(id.isEmpty())continue;if(joined.length()>0)joined.append(',');joined.append(id);}
        prefs.edit().putStringSet(SEEN,seen).putStringSet("enabled",enabled).putString("order",joined.toString()).apply();
    }
}
