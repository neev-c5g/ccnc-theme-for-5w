package kr.blackr.split;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;
import android.os.ResultReceiver;
import android.os.SystemClock;
import java.util.List;

/** Registration endpoint for an ephemeral, process-checked Bluetooth notice host. */
final class BluetoothNoticeProviderBridge {
 private static ResultReceiver host,airHost,stockHost;
 /** Posting package, preference key. Mirrors hook StockNoticeKind. */
 private static final String[][] STOCK={
  {"com.daudio.app.dipo","notice-carplay"},
  {"com.google.android.projection.sink","notice-carplay"},
  {"com.hkmc.telematics.service.apps.climate","notice-smartvent"},
  {"com.android.vehiclesettings","notice-ims"},
  {"com.mobis.voicehandler","notice-voice"},
  {"com.android.btsettings","notice-bluetooth"},
  {"com.hkmc.bluetooth","notice-phone"},
  {"com.daudio.app.dvrs","notice-builtincam"}};
 private static long hostAt;
 static Bundle call(PanelConfigProvider provider,String method,String unused,Bundle extras){
  if(!"bt_notice_register".equals(method) && !"bt_notice_host".equals(method)
          && !"bt_notice_air_host".equals(method) && !"stock_notice_host".equals(method))return null;
  Context context=provider.getContext();int uid=Binder.getCallingUid(),pid=Binder.getCallingPid();
  if("stock_notice_host".equals(method))return stockHost(context,uid,pid);
  if("bt_notice_register".equals(method)){
   if(!isExpectedProcess(context,"com.mobis.splitscreen.right",uid,pid))throw new SecurityException("split process only");
   synchronized(BluetoothNoticeProviderBridge.class){
    host=extras==null?null:(ResultReceiver)extras.getParcelable("host");
    airHost=extras==null?null:(ResultReceiver)extras.getParcelable("air_host");
    stockHost=extras==null?null:(ResultReceiver)extras.getParcelable("stock_host");
    hostAt=SystemClock.elapsedRealtime();
   }
   return new Bundle();
  }
  boolean air="bt_notice_air_host".equals(method);
  if(air ? !isPackageProcess(context,"com.hkmc.telematics.service.apps.climate",uid,pid)
          : !isExpectedProcess(context,"com.android.btsettings",uid,pid))
   throw new SecurityException(air?"climate process only":"Bluetooth settings process only");
  Bundle out=new Bundle();long now=SystemClock.elapsedRealtime();
  SharedPreferences prefs=context.getSharedPreferences("split-widgets",0);
  synchronized(BluetoothNoticeProviderBridge.class){
   ResultReceiver selected=selectedHost(air);
   if(prefs.getBoolean("panel-active",false)&&moduleEnabled()&&selected!=null&&now>=hostAt&&now-hostAt<=2500)out.putParcelable("host",selected);
  }
  return out;
 }
 private static ResultReceiver selectedHost(boolean air){return air?airHost:host;}
 /**
  * Sender lookup for relayed stock notices. The caller must be the exact
  * posting process. The host is returned only when the user moved that
  * notice into the split panel; DiPO also learns the auto-open choice.
  */
 private static Bundle stockHost(Context context,int uid,int pid){
  String preference=null;boolean dipo=false;
  for(String[] entry:STOCK)if(isPackageProcess(context,entry[0],uid,pid)){preference=entry[1];dipo="com.daudio.app.dipo".equals(entry[0]);break;}
  if(preference==null)throw new SecurityException("stock notice sender only");
  SharedPreferences prefs=context.getSharedPreferences("split-widgets",0);
  Bundle out=new Bundle();long now=SystemClock.elapsedRealtime();boolean enabled=moduleEnabled();
  if(dipo)out.putBoolean("auto_open",enabled&&prefs.getBoolean("carplay-auto-open",false));
  synchronized(BluetoothNoticeProviderBridge.class){
   if(enabled&&prefs.getBoolean("panel-active",false)&&prefs.getBoolean(preference,true)
           &&stockHost!=null&&now>=hostAt&&now-hostAt<=2500)out.putParcelable("host",stockHost);
  }
  return out;
 }
 private static boolean isExpectedProcess(Context context,String name,int uid,int pid){
  return uid==Process.SYSTEM_UID && isPackageProcess(context,name,uid,pid);
 }
 /** Synchronous provider calls carry Binder PID; shared UID alone is insufficient. */
 private static boolean isPackageProcess(Context context,String name,int uid,int pid){
  if(context==null || pid<=0)return false;
  try{
   if(context.getPackageManager().getApplicationInfo(name,0).uid!=uid)return false;
   ActivityManager manager=(ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
   List<ActivityManager.RunningAppProcessInfo> running=manager==null?null:manager.getRunningAppProcesses();
   if(running==null)return false;
   for(ActivityManager.RunningAppProcessInfo process:running)
    if(process.pid==pid && process.uid==uid && name.equals(process.processName))return true;
  }catch(PackageManager.NameNotFoundException | RuntimeException ignored){}
  return false;
 }
 /** Same fail-closed HMG public-state check as the main configuration provider. */
 private static boolean moduleEnabled(){
  try{java.io.FileInputStream in=new java.io.FileInputStream("/data/hmgapi/public/state.json");try{
   java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] buffer=new byte[4096];int n;
   while((n=in.read(buffer))!=-1){if(out.size()+n>131072)return false;out.write(buffer,0,n);}
   org.json.JSONObject root=new org.json.JSONObject(new String(out.toByteArray(),"UTF-8"));
   org.json.JSONObject mods=root.optJSONObject("mods"),mod=mods==null?null:(mods.optJSONObject("new-gen-theme-for-5w")!=null?mods.optJSONObject("new-gen-theme-for-5w"):mods.optJSONObject("custom-split-main"));
   return mod!=null&&Boolean.TRUE.equals(mod.opt("enabled"));
  }finally{in.close();}}catch(Exception | LinkageError ignored){return false;}
 }
 private BluetoothNoticeProviderBridge(){}
}
