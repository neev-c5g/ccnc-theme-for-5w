package dev.neev.ccnc_media;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Process;
import android.os.ResultReceiver;
import android.os.SystemClock;
import hmgapi.hook.ModContext;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/** Nonblocking delivery of a stock Bluetooth notification to the split UI. */
final class BluetoothNoticeDispatcher {
 private static final Uri CONFIG=Uri.parse("content://kr.blackr.customsplit.config");
 private static final long HOST_FRESH_MS=2200, ACK_MS=1500;
 private final Context context;private final ModContext mod;private final int notificationId;
 private final ScheduledExecutorService worker;
 private final BluetoothNoticeDeliveryGate gate=new BluetoothNoticeDeliveryGate();
 private final AtomicLong version=new AtomicLong();
 private final ThreadLocal<Boolean> replay=new ThreadLocal<Boolean>();
 private final SecureRandom random;
 private volatile ResultReceiver host;private volatile long hostAt;

 BluetoothNoticeDispatcher(Context context,ModContext mod,int notificationId){
  this(context,mod,notificationId,Executors.newScheduledThreadPool(3),new SecureRandom());
 }
 BluetoothNoticeDispatcher(Context context,ModContext mod,int notificationId,ScheduledExecutorService worker,SecureRandom random){
  if(context==null||mod==null||notificationId==0)throw new IllegalArgumentException();
  if(worker==null||random==null)throw new IllegalArgumentException();
  this.context=context;this.mod=mod;this.notificationId=notificationId;this.worker=worker;this.random=random;
  worker.scheduleWithFixedDelay(()->refreshHost(),0,1,TimeUnit.SECONDS);
 }
 private void refreshHost(){
  try{
   if(!mod.enabled()){host=null;hostAt=0;return;}
   Bundle result=context.getContentResolver().call(CONFIG,"bt_notice_host",null,null);
   ResultReceiver next=result==null?null:(ResultReceiver)result.getParcelable("host");
   host=next;hostAt=next==null?0:SystemClock.elapsedRealtime();
  }catch(RuntimeException | LinkageError ignored){host=null;hostAt=0;}
 }
 private boolean currentHost(long now){long at=hostAt;return host!=null && at>0 && now>=at && now-at<=HOST_FRESH_MS;}
 private boolean sameStockTag(Object tag,Object id){return "BT_SETTINGS_OSD".equals(tag)&&id instanceof Integer&&((Integer)id)==notificationId;}

 /** True only when the caller should defer this one original notify call. */
 boolean defer(NotificationManager manager,Object tag,Object id,Notification stock,BluetoothConnectionEvents.Event event){
  if(Boolean.TRUE.equals(replay.get()) || !sameStockTag(tag,id))return false;
  long seen=version.incrementAndGet();
  if(event==null){gate.breakDuplicateSequence();return false;}
  long now=SystemClock.elapsedRealtime();ResultReceiver target=host;
  if(!mod.enabled() || manager==null || stock==null || target==null || !currentHost(now))return false;
  BluetoothNoticeDeliveryGate.Decision decision=gate.begin(event,now,true,seen);
  if(decision.action==BluetoothNoticeDeliveryGate.Action.SUPPRESS_DUPLICATE)return true;
  if(decision.action!=BluetoothNoticeDeliveryGate.Action.REQUEST)return false;
  final Pending pending=new Pending(manager,stock,event,target,decision.token,seen,now);
  try {
   worker.schedule(()->finish(pending,false),ACK_MS,TimeUnit.MILLISECONDS);
   worker.execute(()->deliver(pending));
   return true;
  }catch(RuntimeException unavailable){
   // No asynchronous work was accepted. The original notify call will proceed.
   pending.done.set(true);gate.resolve(pending.token,SystemClock.elapsedRealtime(),false,version.get());
   pending.stock=null;return false;
  }
 }
 private final class Pending {
  final NotificationManager manager;volatile Notification stock;final BluetoothConnectionEvents.Event event;
  final ResultReceiver target;final long token,version,start,expires;final AtomicBoolean done=new AtomicBoolean();
  volatile BluetoothNoticeEnvelope envelope;volatile byte[] nonce;
  Pending(NotificationManager manager,Notification stock,BluetoothConnectionEvents.Event event,ResultReceiver target,long token,long version,long start){
   this.manager=manager;this.stock=stock;this.event=event;this.target=target;this.token=token;this.version=version;this.start=start;this.expires=start+ACK_MS;
  }
 }
 private void deliver(final Pending pending){
  try {
   if(pending.done.get() || !mod.enabled() || !currentHost(SystemClock.elapsedRealtime())){finish(pending,false);return;}
   BluetoothNoticeEnvelope envelope=BluetoothNoticeEnvelope.create(pending.event,pending.start,pending.expires,random);
   if(envelope==null){finish(pending,false);return;}
   byte[] nonce=envelope.nonceForDelivery();
   synchronized(pending){if(pending.done.get()){envelope.clear();Arrays.fill(nonce,(byte)0);return;}pending.envelope=envelope;pending.nonce=nonce;}
   ResultReceiver response=new ResultReceiver(null){@Override protected void onReceiveResult(int code,Bundle data){
    final int uid=Binder.getCallingUid(),pid=Binder.getCallingPid();
    final byte[] received=data==null?null:data.getByteArray("nonce");
    if(received==null || received.length!=16 || (code!=0 && code!=1))return;
    final byte[] copy=received.clone();
    try{worker.execute(()->{
      try{
       BluetoothNoticeEnvelope current=pending.envelope;
       if(current==null || !expectedSplitProcess(uid,pid) || !current.consumeReply(copy,SystemClock.elapsedRealtime()))return;
       finish(pending,code==1);
      }finally{Arrays.fill(copy,(byte)0);}
    });}catch(RuntimeException ignored){Arrays.fill(copy,(byte)0);}
   }};
   Bundle payload=new Bundle();payload.putString("event",pending.event.name());payload.putLong("expires",pending.expires);
   payload.putByteArray("nonce",nonce.clone());payload.putParcelable("reply",remote(response));
   if(pending.done.get())return;
   pending.target.send(1,payload);
  }catch(RuntimeException | LinkageError failure){finish(pending,false);}
 }
 private static ResultReceiver remote(ResultReceiver receiver){
  Parcel parcel=Parcel.obtain();try{receiver.writeToParcel(parcel,0);parcel.setDataPosition(0);return ResultReceiver.CREATOR.createFromParcel(parcel);}finally{parcel.recycle();}
 }
 private boolean expectedSplitProcess(int uid,int pid){
  if(uid!=Process.SYSTEM_UID || pid<0)return false;
  // ResultReceiver uses a one-way Binder transaction. Android may report PID 0
  // for those callbacks even when the caller is the real host. In that case the
  // one-shot nonce, sent only through the separately validated provider host,
  // supplies request correlation; shared UID is not a unique app identity.
  if(pid==0)return BluetoothNoticeCallerPolicy.accept(uid,pid,Process.SYSTEM_UID,false);
  try{
   if(context.getPackageManager().getApplicationInfo("com.mobis.splitscreen.right",0).uid!=uid)return false;
   ActivityManager am=(ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
   List<ActivityManager.RunningAppProcessInfo> running=am==null?null:am.getRunningAppProcesses();
   if(running==null)return false;
   for(ActivityManager.RunningAppProcessInfo p:running)
    if(p.uid==uid && p.pid==pid && "com.mobis.splitscreen.right".equals(p.processName))
     return BluetoothNoticeCallerPolicy.accept(uid,pid,Process.SYSTEM_UID,true);
  }catch(PackageManager.NameNotFoundException | RuntimeException ignored){}
  return false;
 }
 private void finish(Pending pending,boolean drawn){
  if(!pending.done.compareAndSet(false,true))return;
  boolean accepted=drawn && mod.enabled();
  BluetoothNoticeDeliveryGate.Action outcome=gate.resolve(pending.token,SystemClock.elapsedRealtime(),accepted,version.get());
  Notification original=pending.stock;pending.stock=null;
  byte[] nonce;BluetoothNoticeEnvelope envelope;
  synchronized(pending){nonce=pending.nonce;pending.nonce=null;envelope=pending.envelope;pending.envelope=null;}
  if(outcome!=BluetoothNoticeDeliveryGate.Action.ACCEPT && nonce!=null){
   try{Bundle cancel=new Bundle();cancel.putByteArray("nonce",nonce.clone());pending.target.send(2,cancel);}catch(RuntimeException ignored){}
  }
  if(envelope!=null)envelope.clear();if(nonce!=null)Arrays.fill(nonce,(byte)0);
  if(outcome==BluetoothNoticeDeliveryGate.Action.RESTORE && original!=null){
   try{replay.set(Boolean.TRUE);pending.manager.notify("BT_SETTINGS_OSD",notificationId,original);}
   catch(RuntimeException ignored){}finally{replay.remove();}
  }
 }
}
