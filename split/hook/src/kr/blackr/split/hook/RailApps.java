package kr.blackr.split.hook;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/** Build the same user-app list used by the theme, without an activity in the split process. */
final class RailApps {
    static final class Entry {
        final String key,label;
        Entry(String key,String label){this.key=key;this.label=label;}
    }
    private RailApps(){}
    static List<Entry> discover(Context context){
        PackageManager pm=context.getPackageManager();
        List<Entry> out=new ArrayList<>();HashSet<String> seen=new HashSet<>();
        direct(out,pm,"com.nemesis.manager","com.nemesis.manager.MainActivity","NEMESIS");
        direct(out,pm,"hmgapi.app","hmgapi.app.MainActivity","HMG-API");
        Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for(ResolveInfo info:pm.queryIntentActivities(launcher,0)){
            ActivityInfo activity=info.activityInfo;
            if(activity==null||activity.applicationInfo==null||!activity.exported||!activity.enabled||!activity.applicationInfo.enabled)continue;
            String name=activity.packageName;
            if((activity.applicationInfo.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0
                    ||!seen.add(name)||"dev.blackr.ccnc.shortcuts".equals(name)
                    ||"com.nemesis.manager".equals(name)||"hmgapi.app".equals(name)
                    ||pm.getLaunchIntentForPackage(name)==null)continue;
            CharSequence label=info.loadLabel(pm);out.add(new Entry(name,label==null?name:label.toString()));
        }
        Collections.sort(out,(a,b)->a.label.compareToIgnoreCase(b.label));
        return out;
    }
    private static void direct(List<Entry> out,PackageManager pm,String name,String activity,String label){
        try{
            ComponentName component=new ComponentName(name,activity);ActivityInfo info=pm.getActivityInfo(component,0);
            if(info.enabled&&info.exported&&info.applicationInfo!=null&&info.applicationInfo.enabled)
                out.add(new Entry(component.flattenToString(),label));
        }catch(PackageManager.NameNotFoundException ignored){}
    }
    static boolean launch(Context context,Entry entry){
        if(entry==null)return false;
        try{
            ComponentName component=ComponentName.unflattenFromString(entry.key);
            Intent intent=component!=null?new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(component)
                    :context.getPackageManager().getLaunchIntentForPackage(entry.key);
            if(intent==null)return false;
            ResolveInfo resolved=context.getPackageManager().resolveActivity(intent,0);
            if(resolved==null||resolved.activityInfo==null||!resolved.activityInfo.exported||!resolved.activityInfo.enabled
                    ||resolved.activityInfo.applicationInfo==null||!resolved.activityInfo.applicationInfo.enabled)return false;
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return true;
        }catch(RuntimeException unavailable){return false;}
    }
}
