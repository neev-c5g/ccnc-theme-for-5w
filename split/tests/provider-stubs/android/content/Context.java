package android.content;
import android.content.pm.PackageManager;
public class Context {
 public static final String ACTIVITY_SERVICE="activity";
 public final PackageManager packages=new PackageManager();
 public final android.app.ActivityManager manager=new android.app.ActivityManager();
 public PackageManager getPackageManager(){return packages;}
 public Object getSystemService(String key){return manager;}
 public SharedPreferences getSharedPreferences(String name,int mode){return (key,fallback)->true;}
}
