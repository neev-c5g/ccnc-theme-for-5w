package kr.blackr.split;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.os.Process;
import java.util.Collections;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowBinder;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowPackageManager;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=19,manifest=Config.NONE)
public class PanelConfigProviderTest {
 @Test public void phoneBridgeRequiresBothProcessesAndExpires(){
    Context c=RuntimeEnvironment.getApplication();ApplicationInfo ai=new ApplicationInfo();ai.packageName="com.hkmc.bluetooth";ai.uid=1001;ai.enabled=true;PackageInfo pkg=new PackageInfo();pkg.packageName=ai.packageName;pkg.applicationInfo=ai;((ShadowPackageManager)Shadow.extract(c.getPackageManager())).addPackage(pkg);
    PanelConfigProvider provider=Robolectric.buildContentProvider(PanelConfigProvider.class).create().get();android.os.Bundle phone=new android.os.Bundle();phone.putInt("capabilities",3);phone.putLong("session",77);android.os.Bundle panel=new android.os.Bundle();panel.putBoolean("ready",true);panel.putLong("session",77);android.os.Bundle command=new android.os.Bundle();command.putInt("action",1);command.putLong("session",77);
    ShadowBinder.setCallingUid(12345);try{provider.call("phone_bridge_phone",null,phone);fail("phone only");}catch(SecurityException expected){}try{provider.call("phone_bridge_command",null,command);fail("split only");}catch(SecurityException expected){}
    ShadowBinder.setCallingUid(1001);provider.call("phone_bridge_phone",null,phone);ShadowBinder.setCallingUid(Process.SYSTEM_UID);assertEquals(3,provider.call("phone_bridge_panel",null,panel).getInt("capabilities"));assertTrue(provider.call("phone_bridge_command",null,command).getLong("sequence")>0);
    ShadowBinder.setCallingUid(1001);android.os.Bundle received=provider.call("phone_bridge_phone",null,phone);assertTrue(received.getBoolean("panel_ready"));assertEquals(1,received.getInt("command"));assertEquals(0,provider.call("phone_bridge_phone",null,phone).getInt("command"));
    ShadowLooper.idleMainLooper(3,TimeUnit.SECONDS);assertFalse(provider.call("phone_bridge_phone",null,phone).getBoolean("panel_ready"));ShadowBinder.reset();
 }
 @Test public void barVisibilityOnlyFromNaviAndExpires(){
    Context c=RuntimeEnvironment.getApplication();ApplicationInfo ai=new ApplicationInfo();ai.packageName="com.mnsoft.navi";ai.uid=12346;ai.enabled=true;PackageInfo pkg=new PackageInfo();pkg.packageName=ai.packageName;pkg.applicationInfo=ai;((ShadowPackageManager)Shadow.extract(c.getPackageManager())).addPackage(pkg);
    PanelConfigProvider provider=Robolectric.buildContentProvider(PanelConfigProvider.class).create().get();android.os.Bundle b=new android.os.Bundle();b.putBoolean("visible",true);
    ShadowBinder.setCallingUid(9999);try{provider.call("theme_bar_visible",null,b);fail("unauthorized");}catch(SecurityException expected){}
    ShadowBinder.setCallingUid(12346);ShadowLooper.idleMainLooper(1,TimeUnit.SECONDS);provider.call("theme_bar_visible",null,b);assertTrue(provider.call("theme_bar_state",null,null).getBoolean("visible"));
    ShadowLooper.idleMainLooper(3,TimeUnit.SECONDS);assertFalse(provider.call("theme_bar_state",null,null).getBoolean("visible"));ShadowBinder.reset();
 }
 @Test public void themeHeartbeatRequiresSystemAndExpires(){
    Context c=RuntimeEnvironment.getApplication();PanelConfigProvider provider=Robolectric.buildContentProvider(PanelConfigProvider.class).create().get();
    android.os.Bundle on=new android.os.Bundle();on.putBoolean("active",true);on.putBoolean("preparing",true);ShadowBinder.setCallingUid(12345);try{provider.call("theme_bar_heartbeat",null,on);fail("untrusted sender");}catch(SecurityException expected){}
    ShadowBinder.setCallingUid(Process.SYSTEM_UID);ShadowLooper.idleMainLooper(1,TimeUnit.SECONDS);provider.call("theme_bar_heartbeat",null,on);assertTrue(provider.call("theme_bar_state",null,null).getBoolean("active"));assertTrue(provider.call("theme_bar_state",null,null).getBoolean("preparing"));
    ShadowLooper.idleMainLooper(3,TimeUnit.SECONDS);assertFalse(provider.call("theme_bar_state",null,null).getBoolean("active"));assertFalse(provider.call("theme_bar_state",null,null).getBoolean("preparing"));provider.call("theme_bar_heartbeat",null,on);android.os.Bundle off=new android.os.Bundle();provider.call("theme_bar_heartbeat",null,off);assertFalse(provider.call("theme_bar_state",null,null).getBoolean("active"));ShadowBinder.reset();
 }
 @Test public void snapshotReturnsConfiguredThemeAndDefaultsToDark(){
    Context c=RuntimeEnvironment.getApplication();SharedPreferences p=c.getSharedPreferences("split-widgets",0);p.edit().clear().commit();
    PanelConfigProvider provider=Robolectric.buildContentProvider(PanelConfigProvider.class).create().get();
    ShadowBinder.setCallingUid(Process.SYSTEM_UID);assertEquals("dark",provider.call("snapshot",null,null).getString("theme"));
    p.edit().putString("theme","light").commit();assertEquals("light",provider.call("snapshot",null,null).getString("theme"));
    ShadowBinder.reset();p.edit().clear().commit();
 }
 @Test public void onlyEnabledAddonCanAskToCloseAndOnlySystemReadsConfig(){
    Context c=RuntimeEnvironment.getApplication();SharedPreferences p=c.getSharedPreferences("split-widgets",0);String key="example.widget/.Service#meter";
    ApplicationInfo ai=new ApplicationInfo();ai.packageName="example.widget";ai.uid=12345;ai.enabled=true;PackageInfo pkg=new PackageInfo();pkg.packageName=ai.packageName;pkg.applicationInfo=ai;
    ShadowPackageManager pm=Shadow.extract(c.getPackageManager());pm.addPackage(pkg);
    PanelConfigProvider provider=Robolectric.buildContentProvider(PanelConfigProvider.class).create().get();
    p.edit().clear().putBoolean("panel-active",true).putString("order",key).putStringSet("enabled",Collections.singleton(key)).commit();
    ShadowBinder.setCallingUid(54321);try{provider.call("request_close",null,null);fail("unselected caller");}catch(SecurityException expected){}
    ShadowBinder.setCallingUid(12345);try{provider.call("snapshot",null,null);fail("private config");}catch(SecurityException expected){}
    ShadowLooper.idleMainLooper(2,TimeUnit.SECONDS);assertNotNull(provider.call("request_close",null,null));
    ShadowBinder.setCallingUid(Process.SYSTEM_UID);assertTrue(provider.call("snapshot",null,null).getLong("close_at")>0);
    p.edit().putBoolean("panel-active",false).commit();ShadowBinder.setCallingUid(12345);try{provider.call("request_close",null,null);fail("disabled panel");}catch(SecurityException expected){}
    ShadowBinder.reset();p.edit().clear().commit();
 }
}
