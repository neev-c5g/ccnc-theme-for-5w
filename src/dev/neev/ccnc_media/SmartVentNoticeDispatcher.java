package dev.neev.ccnc_media;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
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

/** Asynchronously replaces only the confirmed climate-app smart ventilation notification. */
final class SmartVentNoticeDispatcher {
    private static final Uri CONFIG=Uri.parse("content://kr.blackr.customsplit.config");
    private static final String TAG="ClimateNotification_SmartVent";
    private static final int ID=15;
    private static final long HOST_FRESH_MS=2200;
    private final Context context;private final ModContext mod;
    private final ScheduledExecutorService worker;
    private final RightNoticeDelivery gate=new RightNoticeDelivery();
    private final AtomicLong version=new AtomicLong();
    private final ThreadLocal<Boolean> replay=new ThreadLocal<Boolean>();
    private final SecureRandom random;
    private volatile ResultReceiver host;private volatile long hostAt;

    SmartVentNoticeDispatcher(Context context,ModContext mod){
        // A stalled provider lookup and a stalled Binder send must not prevent
        // the independent timeout task from restoring the OEM notification.
        this(context,mod,Executors.newScheduledThreadPool(3),new SecureRandom());
    }
    SmartVentNoticeDispatcher(Context context,ModContext mod,ScheduledExecutorService worker,SecureRandom random){
        if(context==null||mod==null||worker==null||random==null)throw new IllegalArgumentException();
        this.context=context;this.mod=mod;this.worker=worker;this.random=random;
        worker.scheduleWithFixedDelay(()->refreshHost(),0,1,TimeUnit.SECONDS);
    }
    private void refreshHost(){
        try{
            if(!mod.enabled()){host=null;hostAt=0;return;}
            Bundle result=context.getContentResolver().call(CONFIG,"bt_notice_air_host",null,null);
            ResultReceiver next=result==null?null:(ResultReceiver)result.getParcelable("host");
            host=next;hostAt=next==null?0:SystemClock.elapsedRealtime();
        }catch(RuntimeException | LinkageError ignored){host=null;hostAt=0;}
    }
    private boolean fresh(long now){long at=hostAt;return host!=null&&at>0&&now>=at&&now-at<=HOST_FRESH_MS;}

    /** Returns true only if the original notification has been scheduled for safe fallback. */
    boolean defer(NotificationManager manager,Object tag,Object id,Notification stock,CharSequence text){
        if(Boolean.TRUE.equals(replay.get())||!TAG.equals(tag)||!Integer.valueOf(ID).equals(id))return false;
        long seen=version.incrementAndGet();
        RightNoticeEvent event=RightNoticeEvent.smartVent(TAG,ID,text);
        long now=SystemClock.elapsedRealtime();ResultReceiver target=host;
        if(manager==null||stock==null||!mod.enabled()||target==null||!fresh(now))return false;
        RightNoticeDelivery.Decision decision=gate.begin(event,true,true,now,seen);
        if(decision.action!=RightNoticeDelivery.Action.REQUEST)return false;
        Pending pending=new Pending(manager,stock,target,decision.token,seen,decision.deadline);
        try{
            worker.schedule(()->finish(pending,false),Math.max(0,decision.deadline-now),TimeUnit.MILLISECONDS);
            worker.execute(()->deliver(pending));
            return true;
        }catch(RuntimeException rejected){
            pending.done.set(true);gate.resolve(pending.token,SystemClock.elapsedRealtime(),false,version.get());
            pending.stock=null;return false;
        }
    }
    private static final class Pending {
        final NotificationManager manager;volatile Notification stock;final ResultReceiver target;
        final long token,version,expires;final AtomicBoolean done=new AtomicBoolean();
        volatile byte[] nonce;
        Pending(NotificationManager manager,Notification stock,ResultReceiver target,long token,long version,long expires){
            this.manager=manager;this.stock=stock;this.target=target;this.token=token;this.version=version;this.expires=expires;
        }
    }
    private void deliver(final Pending pending){
        try{
            if(pending.done.get()||!mod.enabled()||!fresh(SystemClock.elapsedRealtime())){finish(pending,false);return;}
            final byte[] nonce=new byte[16];random.nextBytes(nonce);
            synchronized(pending){if(pending.done.get()){Arrays.fill(nonce,(byte)0);return;}pending.nonce=nonce;}
            ResultReceiver response=new ResultReceiver(null){@Override protected void onReceiveResult(int code,Bundle data){
                final int uid=Binder.getCallingUid(),pid=Binder.getCallingPid();
                final byte[] received=data==null?null:data.getByteArray("nonce");
                if((code!=0&&code!=1)||received==null||received.length!=16)return;
                final byte[] copy=received.clone();
                try{worker.execute(()->{
                    try{
                        byte[] expected=pending.nonce;
                        if(expected==null||!Arrays.equals(expected,copy)||!splitCaller(uid,pid))return;
                        finish(pending,code==1);
                    }finally{Arrays.fill(copy,(byte)0);}
                });}catch(RuntimeException ignored){Arrays.fill(copy,(byte)0);}
            }};
            Bundle payload=new Bundle();payload.putString("event","SMART_VENT");payload.putLong("expires",pending.expires);
            payload.putByteArray("nonce",nonce.clone());payload.putParcelable("reply",remote(response));
            if(!pending.done.get())pending.target.send(1,payload);
        }catch(RuntimeException | LinkageError failure){finish(pending,false);}
    }
    private boolean splitCaller(int uid,int pid){
        if(uid!=Process.SYSTEM_UID||pid<0)return false;
        // ResultReceiver is one-way, so the kernel can report PID 0. The one-shot
        // nonce is returned only to the host obtained via the process-checked provider.
        if(pid==0)return true;
        try{
            if(context.getPackageManager().getApplicationInfo("com.mobis.splitscreen.right",0).uid!=uid)return false;
            ActivityManager am=(ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
            List<ActivityManager.RunningAppProcessInfo> list=am==null?null:am.getRunningAppProcesses();
            if(list!=null)for(ActivityManager.RunningAppProcessInfo p:list)
                if(p.uid==uid&&p.pid==pid&&"com.mobis.splitscreen.right".equals(p.processName))return true;
        }catch(Exception | LinkageError ignored){}
        return false;
    }
    private static ResultReceiver remote(ResultReceiver receiver){
        Parcel parcel=Parcel.obtain();try{receiver.writeToParcel(parcel,0);parcel.setDataPosition(0);return ResultReceiver.CREATOR.createFromParcel(parcel);}finally{parcel.recycle();}
    }
    private void finish(Pending pending,boolean drawn){
        if(!pending.done.compareAndSet(false,true))return;
        RightNoticeDelivery.Action outcome=gate.resolve(pending.token,SystemClock.elapsedRealtime(),drawn&&mod.enabled(),version.get());
        Notification original=pending.stock;pending.stock=null;byte[] nonce;
        synchronized(pending){nonce=pending.nonce;pending.nonce=null;}
        // Restore first: a stalled Binder cancel must not delay the OEM notice.
        if(outcome==RightNoticeDelivery.Action.RESTORE&&original!=null){
            try{replay.set(Boolean.TRUE);pending.manager.notify(TAG,ID,original);}
            catch(RuntimeException | LinkageError ignored){}finally{replay.remove();}
        }
        if(outcome!=RightNoticeDelivery.Action.ACCEPT&&nonce!=null){
            try{Bundle cancel=new Bundle();cancel.putByteArray("nonce",nonce.clone());pending.target.send(2,cancel);}catch(RuntimeException ignored){}
        }
        if(nonce!=null)Arrays.fill(nonce,(byte)0);
    }
}
