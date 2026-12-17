package dev.neev.ccnc_media;
import android.app.*;import android.content.Context;import android.os.*;import hmgapi.hook.ModContext;import java.security.SecureRandom;import java.util.concurrent.*;
public final class BluetoothNoticeDispatcherTest {
 static void ok(boolean b,String why){if(!b)throw new AssertionError(why);}
 static void waitUntil(java.util.function.BooleanSupplier test,long max)throws Exception{long end=System.nanoTime()+max*1000000L;while(!test.getAsBoolean()&&System.nanoTime()<end)Thread.sleep(10);ok(test.getAsBoolean(),"timed out");}
 static class Mod extends ModContext{volatile boolean on=true;@Override public boolean enabled(){return on;}}
 static class Host extends ResultReceiver {volatile int mode,requests,cancels;volatile Bundle last; Host(){super(null);}
  @Override protected void onReceiveResult(int code,Bundle b){if(code==2){cancels++;return;}requests++;last=b;if(mode==3)throw new IllegalStateException();if(mode==1||mode==2){Bundle reply=new Bundle();reply.putByteArray("nonce",b.getByteArray("nonce"));((ResultReceiver)b.getParcelable("reply")).send(mode==1?1:0,reply);}}
  void respond(boolean shown){Bundle reply=new Bundle();reply.putByteArray("nonce",last.getByteArray("nonce"));((ResultReceiver)last.getParcelable("reply")).send(shown?1:0,reply);}
 }
 static Context context(Host h){Context c=new Context();c.resolver.host=h;ActivityManager.RunningAppProcessInfo p=new ActivityManager.RunningAppProcessInfo();p.uid=1000;p.pid=123;p.processName="com.mobis.splitscreen.right";c.am.running.add(p);return c;}
 public static void main(String[] args)throws Exception {
  ScheduledExecutorService worker=Executors.newScheduledThreadPool(3);try{
   Host h=new Host();Context c=context(h);Mod mod=new Mod();NotificationManager manager=new NotificationManager();
   BluetoothNoticeDispatcher d=new BluetoothNoticeDispatcher(c,mod,77,worker,new SecureRandom());Thread.sleep(100);
   Notification n=new Notification();h.mode=1;
   ok(d.defer(manager,"BT_SETTINGS_OSD",77,n,BluetoothConnectionEvents.Event.A2DP_CONNECTED),"defer when host available");
   waitUntil(()->h.requests==1,500);waitUntil(()->h.last!=null&&h.last.getString("event")!=null,500);
   ok("A2DP_CONNECTED".equals(h.last.getString("event")) && h.last.getString("name")==null,"only event sent");
   Thread.sleep(100);ok(manager.posts==0,"no stock after success");
   ok(d.defer(manager,"BT_SETTINGS_OSD",77,new Notification(),BluetoothConnectionEvents.Event.AUDIO_CONNECTED),"duplicate suppressed");
   Thread.sleep(30);ok(h.requests==1,"duplicate not shown again");
   h.mode=2;Notification failed=new Notification();ok(d.defer(manager,"BT_SETTINGS_OSD",77,failed,BluetoothConnectionEvents.Event.A2DP_DISCONNECTED),"defer rejected UI");
   waitUntil(()->manager.posts==1,800);ok(manager.last==failed,"failed request restores original");
   h.mode=0;Notification timed=new Notification();ok(d.defer(manager,"BT_SETTINGS_OSD",77,timed,BluetoothConnectionEvents.Event.HFP_CONNECTED),"defer timeout");
   waitUntil(()->manager.posts==2,2200);ok(manager.last==timed && h.cancels>=1,"timeout restores and cancels");
   Notification old=new Notification();final int oldBase=h.requests;ok(d.defer(manager,"BT_SETTINGS_OSD",77,old,BluetoothConnectionEvents.Event.DEVICE_CONNECTED),"defer old");
   waitUntil(()->h.requests>oldBase,500);Notification newer=new Notification();ok(!d.defer(manager,"BT_SETTINGS_OSD",77,newer,null),"unrelated stock passes");manager.notify("BT_SETTINGS_OSD",77,newer);h.respond(false);Thread.sleep(150);ok(manager.posts==3 && manager.last==newer,"stale fallback never replaces newer post");
   Notification whileDisabled=new Notification();final int disableBase=h.requests;ok(d.defer(manager,"BT_SETTINGS_OSD",77,whileDisabled,BluetoothConnectionEvents.Event.DEVICE_DISCONNECTED),"defer before disable");
   waitUntil(()->h.requests>disableBase,500);mod.on=false;h.respond(true);
   waitUntil(()->manager.posts==4,800);ok(manager.last==whileDisabled,"disable during display restores original");
   ok(!d.defer(manager,"BT_SETTINGS_OSD",77,new Notification(),BluetoothConnectionEvents.Event.A2DP_CONNECTED),"disabled keeps stock");
   ok(!d.defer(manager,"another",77,new Notification(),BluetoothConnectionEvents.Event.A2DP_CONNECTED),"other tag untouched");
   mod.on=true;Thread.sleep(1100);h.mode=1;Binder.pid=999;Notification forged=new Notification();
   ok(d.defer(manager,"BT_SETTINGS_OSD",77,forged,BluetoothConnectionEvents.Event.HFP_DISCONNECTED),"untrusted ACK setup");
   waitUntil(()->manager.posts==5,2200);ok(manager.last==forged,"unknown sender cannot suppress original");Binder.pid=123;
   h.mode=0;Notification delayed=new Notification();final int differentTagBase=h.requests;
   ok(d.defer(manager,"BT_SETTINGS_OSD",77,delayed,BluetoothConnectionEvents.Event.HFP_CONNECTED),"pending before other tag");
   waitUntil(()->h.requests>differentTagBase,500);Notification otherTag=new Notification();
   ok(!d.defer(manager,"OTHER_OSD",88,otherTag,null),"unrelated notification passes");manager.notify("OTHER_OSD",88,otherTag);
   h.respond(false);waitUntil(()->manager.posts==7,800);ok(manager.last==delayed,"unrelated tag does not discard failed BT notice");
   h.mode=1;Binder.pid=0;final int oneWayBase=h.requests;
   ok(d.defer(manager,"BT_SETTINGS_OSD",77,new Notification(),BluetoothConnectionEvents.Event.COMBINED_CONNECTED),"one-way ACK setup");
   waitUntil(()->h.requests>oneWayBase,500);Thread.sleep(100);ok(manager.posts==7,"valid zero PID one-way ACK accepted");
   Binder.uid=1001;Notification wrongUid=new Notification();
   ok(d.defer(manager,"BT_SETTINGS_OSD",77,wrongUid,BluetoothConnectionEvents.Event.COMBINED_DISCONNECTED),"wrong UID ACK setup");
   waitUntil(()->manager.posts==8,2200);ok(manager.last==wrongUid,"wrong UID ACK restores stock");Binder.uid=1000;Binder.pid=123;
   ScheduledExecutorService noHostWorker=Executors.newScheduledThreadPool(3);
   try{Context noHost=context(null);BluetoothNoticeDispatcher noHostBridge=new BluetoothNoticeDispatcher(noHost,mod,77,noHostWorker,new SecureRandom());Thread.sleep(100);
    ok(!noHostBridge.defer(manager,"BT_SETTINGS_OSD",77,new Notification(),BluetoothConnectionEvents.Event.A2DP_CONNECTED),"missing host leaves stock immediate");
   }finally{noHostWorker.shutdownNow();}
   System.out.println("Bluetooth notice dispatcher passed");
  }finally{worker.shutdownNow();}
 }
}
