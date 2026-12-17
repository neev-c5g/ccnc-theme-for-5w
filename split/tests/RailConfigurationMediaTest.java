package kr.blackr.split;

import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** The new optional shortcut must preserve old layouts and the user's saved order. */
public final class RailConfigurationMediaTest {
    private static void check(boolean condition){if(!condition)throw new AssertionError();}
    public static void main(String[] args){
        Map<String,Object> values=new HashMap<>();
        SharedPreferences prefs=(SharedPreferences)Proxy.newProxyInstance(SharedPreferences.class.getClassLoader(),
                new Class<?>[]{SharedPreferences.class},(proxy,method,arguments)->{
                    if(method.getName().equals("getString")||method.getName().equals("getBoolean")||method.getName().equals("getInt"))
                        return values.containsKey(arguments[0])?values.get(arguments[0]):arguments[1];
                    throw new UnsupportedOperationException(method.getName());
                });
        check(!Arrays.asList(RailConfiguration.custom(prefs)).contains("media"));
        check(!Arrays.asList(RailConfiguration.custom(prefs)).contains("apps"));
        values.put("rail-items","temperature,media,apps,passenger");
        check(Arrays.equals(RailConfiguration.custom(prefs),new String[]{"temperature","media","apps","passenger"}));
        check(RailConfiguration.used(Arrays.asList(RailConfiguration.custom(prefs)))==6);
        values.put("rail-preset","winter");
        check(!Arrays.asList(RailConfiguration.effective(prefs)).contains("media"));
        check(Arrays.equals(RailConfiguration.effective(prefs),new String[]{"temperature","wheel","heater","fan","front","rear","passenger"}));
        values.put("rail-preset","summer");
        check(Arrays.equals(RailConfiguration.effective(prefs),new String[]{"temperature","ac","fan","sync","intake","air","passenger"}));
        values.put("rail-covers-footer",false);
        check(RailConfiguration.capacity(prefs)==9);
        check(Arrays.equals(RailConfiguration.effective(prefs),new String[]{"temperature","ac","fan","sync","intake","air","passenger"}));
        values.put("rail-preset","winter");
        check(Arrays.equals(RailConfiguration.effective(prefs),new String[]{"temperature","wheel","heater","fan","front","rear","passenger"}));
        values.put("rail-covers-footer",true);
        check(RailConfiguration.capacity(prefs)==10);
        values.put("rail-preset","custom");
        check(Arrays.asList(RailConfiguration.effective(prefs)).contains("media"));
        check(Arrays.asList(RailConfiguration.effective(prefs)).contains("apps"));
        check(RailConfiguration.customOrder(prefs).containsAll(Arrays.asList("sync","heater","ac")));
        // Check every supported selection against the car's compact row sizes,
        // leaving the actual touch targets intact even in the densest layout.
        for(int cover=0;cover<=1;cover++){
            values.put("rail-covers-footer",cover==1);
            int capacity=RailConfiguration.capacity(prefs),available=(cover==1?720:635)-32;
            int n=RailConfiguration.IDS.length;
            for(int bits=0;bits<(1<<n);bits++){
                int used=0,height=0,count=0;
                for(int i=0;i<n;i++)if((bits&(1<<i))!=0){
                    String id=RailConfiguration.IDS[i];used+=RailConfiguration.cost(id);count++;
                    height+=id.equals("temperature")||id.equals("passenger")?144:id.equals("fan")||id.equals("wheel")?70:id.equals("front")||id.equals("rear")?55:42;
                }
                if(used<=capacity)check(height+Math.max(0,count-1)<=available);
            }
        }
    }
}
