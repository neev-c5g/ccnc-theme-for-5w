package kr.blackr.split;

import android.content.ComponentName;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;

/** Keep the built-in clock available while preserving page order. */
final class BuiltinDefaults {
 static final String CLOCK=new ComponentName("kr.blackr.customsplit","kr.blackr.split.clock.ClockWidgetService").flattenToString()+"#clock";
 private BuiltinDefaults(){}
 static synchronized void ensure(SharedPreferences prefs){
  synchronized(prefs){
  String order=prefs.getString("order","");
  java.util.LinkedHashSet<String> pages=new java.util.LinkedHashSet<>();
  for(String key:order.split(","))if(!key.isEmpty())pages.add(key);
  pages.add(CLOCK);
  String normalized=android.text.TextUtils.join(",",pages);
  Set<String> enabled=new HashSet<String>(prefs.getStringSet("enabled",new HashSet<String>()));
  if(enabled.add(CLOCK)||!order.equals(normalized))
   prefs.edit().putString("order",normalized).putStringSet("enabled",enabled).commit();
  }
 }
}
