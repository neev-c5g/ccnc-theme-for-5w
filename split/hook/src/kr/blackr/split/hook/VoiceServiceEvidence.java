package kr.blackr.split.hook;

import android.os.IBinder;
import java.lang.reflect.Method;

/** Read the OEM service directly; IDLE alone never proves its window is absent. */
final class VoiceServiceEvidence {
    enum State { UNKNOWN, IDLE, ACTIVE }
    interface Port { IBinder service() throws Exception; Object asInterface(IBinder binder) throws Exception; int status(Object target) throws Exception; }
    static State read(Port port){
        if(port==null)return State.UNKNOWN;
        try{
            IBinder binder=port.service();
            if(binder==null||!binder.isBinderAlive()||!binder.pingBinder())return State.UNKNOWN;
            Object target=port.asInterface(binder);if(target==null)return State.UNKNOWN;
            int status=port.status(target);
            if(!binder.isBinderAlive()||!binder.pingBinder())return State.UNKNOWN;
            return status==0?State.IDLE:status==1?State.ACTIVE:State.UNKNOWN;
        }catch(Exception | LinkageError ignored){return State.UNKNOWN;}
    }
    /** Reflection is intentionally limited to the names verified in this firmware. */
    static Port platform(){
        return new Port(){
            public IBinder service()throws Exception{
                Class<?> manager=Class.forName("android.os.ServiceManager");
                Object value=manager.getMethod("getService",String.class).invoke(null,"voicerecognition");
                return value instanceof IBinder?(IBinder)value:null;
            }
            public Object asInterface(IBinder binder)throws Exception{
                Class<?> stub=Class.forName("android.voicerecognition.IVRManager$Stub");
                return stub.getMethod("asInterface",IBinder.class).invoke(null,binder);
            }
            public int status(Object target)throws Exception{
                Class<?> api=Class.forName("android.voicerecognition.IVRManager");
                if(!api.isInstance(target))throw new IllegalStateException("voice service interface mismatch");
                Method getter=api.getMethod("getVRStatus");Object result=getter.invoke(target);
                if(!(result instanceof Integer))throw new IllegalStateException("voice service status missing");
                return (Integer)result;
            }
        };
    }
    private VoiceServiceEvidence(){}
}
