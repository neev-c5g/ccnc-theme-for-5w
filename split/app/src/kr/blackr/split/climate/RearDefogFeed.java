package kr.blackr.split.climate;

import android.content.Context;
import android.os.IInterface;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Receives BCM's confirmed rear defogger state and sends the observed VR command. */
final class RearDefogFeed {
    private final Context context;
    private Object bcm, listener, vr;
    private Method remove, send;
    private Field service, status, rearState, vrService;

    RearDefogFeed(Context context){this.context=context;}

    void connect() throws Exception {
        ClassLoader loader=context.getClassLoader();
        Class<?> vehicle=Class.forName("com.hkmc.VehicleInfoManager",true,loader);
        Object source=vehicle.getMethod("getInstance",Context.class).invoke(null,context);
        String name=(String)vehicle.getField("BCM_SERVICE").get(null);
        Object manager=vehicle.getMethod("getService",String.class).invoke(source,name);
        if(manager==null)throw new IllegalStateException("BCM unavailable");
        Class<?> type=manager.getClass();
        Class<?> listenerType=Class.forName("com.hkmc.bcm.BCMTeleHeatingStatusListener",true,loader);
        Object callback=listenerType.newInstance();
        Method add=type.getMethod("addTeleHeatingStatusListener",listenerType);
        Method nextRemove=type.getMethod("removeTeleHeatingStatusListener",listenerType);
        Field nextService=type.getDeclaredField("mService");nextService.setAccessible(true);
        Field nextStatus=type.getDeclaredField("mTeleHeatingStatusInfo");nextStatus.setAccessible(true);
        Object info=nextStatus.get(manager);
        if(info==null)throw new IllegalStateException("BCM status unavailable");
        Field nextRear=info.getClass().getDeclaredField("mDefoggerState");nextRear.setAccessible(true);
        Class<?> vrType=Class.forName("com.hkmc.vr.VRManager",true,loader);
        Object vrManager=vrType.getConstructor(Context.class).newInstance(context);
        Method nextSend=vrType.getMethod("set_RrDefogger_Cmd_AVN",int.class);
        Field nextVrService=vrType.getDeclaredField("sService");nextVrService.setAccessible(true);
        add.invoke(manager,callback);
        bcm=manager;listener=callback;remove=nextRemove;service=nextService;status=nextStatus;rearState=nextRear;
        vr=vrManager;send=nextSend;vrService=nextVrService;
    }

    private static boolean alive(Object remote){
        return remote instanceof IInterface && ((IInterface)remote).asBinder()!=null && ((IInterface)remote).asBinder().isBinderAlive();
    }
    boolean connected(){
        try{return bcm!=null&&alive(service.get(bcm))&&alive(vrService.get(null));}
        catch(Exception | LinkageError failure){return false;}
    }
    int state(){
        try{
            if(bcm==null || !alive(service.get(bcm)))return -1;
            Object info=status.get(bcm);
            int value=info==null?-1:rearState.getInt(info);
            return value==0||value==1?value:-1;
        }catch(Exception | LinkageError failure){return -1;}
    }
    boolean send(int value){
        try{
            if((value!=0&&value!=1)||state()<0||send==null||!alive(vrService.get(null)))return false;
            send.invoke(vr,value);return true;
        }catch(Exception | LinkageError failure){return false;}
    }
    void close(){
        try{if(remove!=null&&bcm!=null&&listener!=null)remove.invoke(bcm,listener);}catch(Exception | LinkageError ignored){}
        bcm=null;listener=null;vr=null;remove=null;send=null;service=null;status=null;rearState=null;vrService=null;
    }
}
