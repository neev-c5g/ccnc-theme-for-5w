package kr.blackr.split.hook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.IntentFilter;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Method;

/**
 * The stock split screen hides itself on VR_START because the stock voice screen used the right
 * panel. With the restyled pill at the top that hides the widget for nothing (the user, 2026-12-16 car
 * log: "Received ACTION_VR_START"). The start is held back; it is handed over late only if the
 * stock voice screen (results list) really shows. Split screen process, UI thread.
 */
final class VoiceSplitGate {
    static final String START="com.mobis.intent.action.VR_START",BEGIN="com.mobis.intent.action.VR_ACTIVITY_BEGIN",
            FINISH="com.mobis.intent.action.VR_FINISH",CMD="com.mobis.intent.action.VR_CMD";
    /** Original receiver -> its gate, so the stock unregisterReceiver(original) still finds it. */
    private static final java.util.Map<BroadcastReceiver,Gate> gates=java.util.Collections.synchronizedMap(new java.util.WeakHashMap<BroadcastReceiver,Gate>());
    private static boolean installed;
    private static volatile boolean holdEnabled=true;
    private static Gate gate;

    private VoiceSplitGate(){}

    static void install(final ModContext mod){
        if(installed)return;
        try{
            MethodHook hook=new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{
                        if(p.args==null||p.args.length<2||!(p.args[0] instanceof BroadcastReceiver)||!(p.args[1] instanceof IntentFilter))return;
                        IntentFilter f=(IntentFilter)p.args[1];
                        // Only SplitScreenHome's own VR receiver (START+FINISH+CMD). Other stock views also listen
                        // for VR_START (connectivity regulation) and unregister later; 1.0.12 wrapped those too
                        // and the split screen crashed with "Receiver not registered" (car 2026-12-16 17:55).
                        if(!f.hasAction(START)||!f.hasAction(CMD)||p.args[0] instanceof Gate)return;
                        BroadcastReceiver original=(BroadcastReceiver)p.args[0];
                        Gate g=gates.get(original);
                        if(g==null){g=new Gate(original);gates.put(original,g);}
                        p.args[0]=g;gate=g;
                    }catch(RuntimeException | LinkageError ignored){}
                }
            };
            Method two=ContextWrapper.class.getDeclaredMethod("registerReceiver",BroadcastReceiver.class,IntentFilter.class);
            Bridge.hookMethod(two,hook);
            try{
                Method four=ContextWrapper.class.getDeclaredMethod("registerReceiver",BroadcastReceiver.class,IntentFilter.class,String.class,android.os.Handler.class);
                Bridge.hookMethod(four,hook);
            }catch(NoSuchMethodException ignored){}
            Method unregister=ContextWrapper.class.getDeclaredMethod("unregisterReceiver",BroadcastReceiver.class);
            Bridge.hookMethod(unregister,new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{
                        if(p.args==null||p.args.length!=1||!(p.args[0] instanceof BroadcastReceiver)||p.args[0] instanceof Gate)return;
                        Gate g=gates.remove(p.args[0]);
                        if(g!=null){p.args[0]=g;if(gate==g)gate=null;}
                    }catch(RuntimeException | LinkageError ignored){}
                }
            });
            installed=true;
        }catch(Exception | LinkageError failure){
            try{mod.log("voice split gate unavailable: "+failure);}catch(RuntimeException | LinkageError ignored){}
        }
    }
    /** Voice skin on (from the panel config); off means the stock behaviour, start passed at once. */
    static void setHold(boolean hold){holdEnabled=hold;if(!hold)release();}
    /** The stock voice screen is up (not the pill): let the stock split make room as before. */
    static void release(){Gate g=gate;if(g!=null)g.release();}
    static boolean holding(){Gate g=gate;return g!=null&&g.held!=null;}

    static final class Gate extends BroadcastReceiver{
        final BroadcastReceiver original;
        Intent held;Context heldContext;boolean forwarded;
        Gate(BroadcastReceiver original){this.original=original;}
        @Override public void onReceive(Context context,Intent intent){
            String action=intent==null?null:intent.getAction();
            if((START.equals(action)||BEGIN.equals(action))&&holdEnabled){
                if(forwarded){pass(context,intent);return;}
                if(held==null||START.equals(action)){held=intent;heldContext=context;}
                return;
            }
            if(FINISH.equals(action)){
                boolean wasForwarded=forwarded;held=null;heldContext=null;forwarded=false;
                if(wasForwarded||!holdEnabled)pass(context,intent);
                return;
            }
            if(START.equals(action)||BEGIN.equals(action))forwarded=true;
            pass(context,intent);
        }
        void release(){
            Intent i=held;Context c=heldContext;held=null;heldContext=null;
            if(i==null)return;
            forwarded=true;pass(c,i);
        }
        private void pass(Context c,Intent i){
            try{original.onReceive(c,i);}catch(RuntimeException ignored){}
        }
    }
}
