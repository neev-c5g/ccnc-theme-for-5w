package dev.neev.ccnc_media;
import android.app.*;
import android.content.Context;
import android.os.*;
import hmgapi.hook.ModContext;
import java.security.SecureRandom;
import java.util.concurrent.*;

public final class SmartVentNoticeDispatcherTest {
 static void ok(boolean value,String why){if(!value)throw new AssertionError(why);}
 static void until(java.util.function.BooleanSupplier test,long ms)throws Exception{
  long end=System.nanoTime()+ms*1000000L;while(!test.getAsBoolean()&&System.nanoTime()<end)Thread.sleep(10);
  ok(test.getAsBoolean(),"timed out");
 }
 static class Mod extends ModContext{volatile boolean on=true;@Override public boolean enabled(){return on;}}
 static class Host extends ResultReceiver{
  volatile int mode,requests,cancels;volatile Bundle last;
  final CountDownLatch release=new CountDownLatch(1);
  Host(){super(null);}
  @Override protected void onReceiveResult(int code,Bundle b){
   if(code==2){cancels++;if(mode==5)try{release.await();}catch(InterruptedException e){Thread.currentThread().interrupt();}return;}requests++;last=b;
   if(mode==1||mode==2)respond(mode==1);
   if(mode==3){Bundle b2=new Bundle();byte[] wrong=b.getByteArray("nonce").clone();wrong[0]^=1;b2.putByteArray("nonce",wrong);((ResultReceiver)b.getParcelable("reply")).send(1,b2);}
   if(mode==4)try{release.await();}catch(InterruptedException e){Thread.currentThread().interrupt();}
  }
  void respond(boolean shown){Bundle b=new Bundle();b.putByteArray("nonce",last.getByteArray("nonce"));((ResultReceiver)last.getParcelable("reply")).send(shown?1:0,b);}
 }
 static Context context(Host host){
  Context c=new Context();c.resolver.host=host;ActivityManager.RunningAppProcessInfo p=new ActivityManager.RunningAppProcessInfo();
  p.uid=1000;p.pid=123;p.processName="com.mobis.splitscreen.right";c.am.running.add(p);return c;
 }
 public static void main(String[] args)throws Exception{
  ScheduledExecutorService worker=Executors.newScheduledThreadPool(2);
  try{
   Host h=new Host();Mod mod=new Mod();NotificationManager manager=new NotificationManager();
   SmartVentNoticeDispatcher d=new SmartVentNoticeDispatcher(context(h),mod,worker,new SecureRandom());Thread.sleep(100);
   String text=SmartVentNoticePolicy.START_TEXT;
   ok(!d.defer(manager,"DATCService",15,new Notification(),text),"foreign tag stays stock");
   ok(!d.defer(manager,"ClimateNotification_SmartVent",15,new Notification(),"other"),"unknown text stays stock");
   h.mode=1;ok(d.defer(manager,"ClimateNotification_SmartVent",15,new Notification(),text),"matched event is deferred");
   until(()->h.requests==1,500);Thread.sleep(100);
   ok(manager.posts==0&&"SMART_VENT".equals(h.last.getString("event")),"draw ACK removes stock without sending arbitrary text");
   h.mode=2;Notification rejected=new Notification();
   ok(d.defer(manager,"ClimateNotification_SmartVent",15,rejected,text),"second event deferred");
   until(()->manager.posts==1,800);ok(manager.last==rejected,"negative ACK restores original");
   h.mode=0;Notification timeout=new Notification();
   ok(d.defer(manager,"ClimateNotification_SmartVent",15,timeout,text),"timeout event deferred");
   until(()->manager.posts==2,2200);ok(manager.last==timeout&&h.cancels>0,"timeout cancels and restores original");
   int before=h.requests;Notification old=new Notification();
   ok(d.defer(manager,"ClimateNotification_SmartVent",15,old,text),"old event deferred");
   until(()->h.requests>before,500);Notification newer=new Notification();
   ok(!d.defer(manager,"ClimateNotification_SmartVent",15,newer,"unrecognised newer message"),"unknown newer post passes");
   manager.notify("ClimateNotification_SmartVent",15,newer);h.respond(false);Thread.sleep(100);
   ok(manager.posts==3&&manager.last==newer,"old fallback must not replace newer stock notification");
   h.mode=1;Binder.pid=999;Notification forged=new Notification();
   ok(d.defer(manager,"ClimateNotification_SmartVent",15,forged,text),"forged sender test");
   until(()->manager.posts==4,2200);ok(manager.last==forged,"unverified PID cannot suppress stock");
   Binder.pid=0;int base=h.requests;ok(d.defer(manager,"ClimateNotification_SmartVent",15,new Notification(),text),"one-way ACK test");
   until(()->h.requests>base,500);Thread.sleep(100);ok(manager.posts==4,"one-way PID zero accepted with nonce");
   Binder.uid=1001;Notification wrong=new Notification();
   ok(d.defer(manager,"ClimateNotification_SmartVent",15,wrong,text),"wrong UID ACK test");
   until(()->manager.posts==5,2200);ok(manager.last==wrong,"wrong UID restores stock");
   Binder.uid=1000;Binder.pid=123;
   h.mode=3;Notification badNonce=new Notification();
   ok(d.defer(manager,"ClimateNotification_SmartVent",15,badNonce,text),"forged nonce test");
   until(()->manager.posts==6,2200);ok(manager.last==badNonce,"forged nonce cannot suppress stock");
   ScheduledExecutorService missingWorker=Executors.newScheduledThreadPool(2);
   try{SmartVentNoticeDispatcher missing=new SmartVentNoticeDispatcher(context(null),mod,missingWorker,new SecureRandom());Thread.sleep(100);
    ok(!missing.defer(manager,"ClimateNotification_SmartVent",15,new Notification(),text),"missing host leaves stock immediate");
   }finally{missingWorker.shutdownNow();}
   ScheduledExecutorService stalledWorker=Executors.newScheduledThreadPool(3);CountDownLatch releaseProvider=new CountDownLatch(1);
   Host stalledHost=new Host();Context stalledContext=context(stalledHost);
   android.content.ContentResolver oldResolver=stalledContext.resolver;
   stalledContext.resolver=new android.content.ContentResolver(){int calls;
    @Override public Bundle call(android.net.Uri u,String method,String arg,Bundle extras){
     if(++calls>1)try{releaseProvider.await();}catch(InterruptedException e){Thread.currentThread().interrupt();}
     return oldResolver.call(u,method,arg,extras);
    }
   };
   try{
    SmartVentNoticeDispatcher stalled=new SmartVentNoticeDispatcher(stalledContext,mod,stalledWorker,new SecureRandom());Thread.sleep(100);
    stalledHost.mode=4;Notification blocked=new Notification();
    ok(stalled.defer(manager,"ClimateNotification_SmartVent",15,blocked,text),"stalled IPC deferred");
    until(()->stalledHost.requests==1,500);until(()->manager.posts==7,2200);
    ok(manager.last==blocked,"blocked provider and host cannot prevent timeout restoration");
   }finally{releaseProvider.countDown();stalledHost.release.countDown();stalledWorker.shutdownNow();}
   ScheduledExecutorService cancelWorker=Executors.newScheduledThreadPool(3);Host cancelHost=new Host();
   try{SmartVentNoticeDispatcher cancelBridge=new SmartVentNoticeDispatcher(context(cancelHost),mod,cancelWorker,new SecureRandom());Thread.sleep(100);
    cancelHost.mode=5;Notification blockedCancel=new Notification();
    ok(cancelBridge.defer(manager,"ClimateNotification_SmartVent",15,blockedCancel,text),"blocked cancellation test");
    until(()->manager.posts==8,2200);ok(manager.last==blockedCancel,"stock restored before stalled cancel");
   }finally{cancelHost.release.countDown();cancelWorker.shutdownNow();}
   System.out.println("Smart ventilation dispatcher passed");
  }finally{worker.shutdownNow();}
 }
}
