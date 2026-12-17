package kr.blackr.split;
import android.app.ActivityManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.ResultReceiver;

public final class BluetoothNoticeProviderBridgeTest {
 static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
 static ActivityManager.RunningAppProcessInfo process(String name,int uid,int pid){
  ActivityManager.RunningAppProcessInfo p=new ActivityManager.RunningAppProcessInfo();p.processName=name;p.uid=uid;p.pid=pid;return p;
 }
 static boolean denied(PanelConfigProvider p,String method){try{BluetoothNoticeProviderBridge.call(p,method,null,null);return false;}catch(SecurityException expected){return true;}}
 public static void main(String[] args)throws Exception{
  PanelConfigProvider provider=new PanelConfigProvider();
  provider.context.manager.running.add(process("com.mobis.splitscreen.right",1000,1));
  provider.context.manager.running.add(process("com.android.btsettings",1000,2));
  provider.context.manager.running.add(process("com.hkmc.telematics.service.apps.climate",1000,3));
  provider.context.manager.running.add(process("unrelated",1000,4));
  Binder.uid=1000;Binder.pid=1;
  Bundle registration=new Bundle();ResultReceiver btHost=new ResultReceiver(null),airHost=new ResultReceiver(null);
  registration.putParcelable("host",btHost);registration.putParcelable("air_host",airHost);
  check(BluetoothNoticeProviderBridge.call(provider,"bt_notice_register",null,registration)!=null,"split process can register");
  java.lang.reflect.Method selector=BluetoothNoticeProviderBridge.class.getDeclaredMethod("selectedHost",Boolean.TYPE);selector.setAccessible(true);
  check(selector.invoke(null,false)==btHost&&selector.invoke(null,true)==airHost,"each verified source gets its own capability");
  check(denied(provider,"bt_notice_air_host"),"split process is not climate sender");
  Binder.pid=2;check(denied(provider,"bt_notice_air_host"),"same UID bluetooth cannot acquire climate host");
  check(BluetoothNoticeProviderBridge.call(provider,"bt_notice_host",null,null)!=null,"bluetooth sender may acquire");
  Binder.pid=3;check(BluetoothNoticeProviderBridge.call(provider,"bt_notice_air_host",null,null)!=null,"climate sender may acquire");
  check(denied(provider,"bt_notice_host"),"climate process cannot acquire bluetooth host");
  Binder.pid=4;check(denied(provider,"bt_notice_register")&&denied(provider,"bt_notice_air_host"),"same UID other app denied");
  Binder.pid=0;check(denied(provider,"bt_notice_air_host"),"PID zero cannot acquire capability");
  Binder.pid=3;Binder.uid=1001;check(denied(provider,"bt_notice_air_host"),"wrong UID denied");
  System.out.println("Bluetooth notice provider process checks passed");
 }
}
