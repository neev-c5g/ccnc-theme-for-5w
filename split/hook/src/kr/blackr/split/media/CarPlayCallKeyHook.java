package kr.blackr.split.media;

import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Method;

/** Installs {@link CarPlayCallKey} in the pinned DiPO build; runs only in the DiPO process. */
public final class CarPlayCallKeyHook {
    private static final String DIPO="com.daudio.app.dipo";
    private static final String TARGET_MD5="3b26cdcbf3c43f75623311f2bdfc3471";
    private static boolean installed;
    private CarPlayCallKeyHook(){}
    public static synchronized void install(final ModContext mod,LoadedApp app){
        if(installed||app==null||app.classLoader==null||!DIPO.equals(app.packageName))return;
        try{
            if(!TARGET_MD5.equals(ModContext.md5("/system/app/HKMC_DiPO.odex"))){mod.log("CarPlay call key: unsupported DiPO build");return;}
            ClassLoader loader=app.classLoader;
            Class<?> service=Class.forName("com.daudio.app.dipo.service.DipoService",false,loader);
            Class<?> listener=Class.forName("com.daudio.app.dipo.service.q",false,loader);
            final Class<?> telephony=Class.forName("com.daudio.app.dipo.telechips.CarPlayTelephony",false,loader);
            Class<?> transport=Class.forName("com.daudio.app.dipo.telechips.CarPlayTransportType",false,loader);
            final Object drop=constant(telephony,"Drop");
            final Method owners=service.getDeclaredMethod("fM");owners.setAccessible(true);
            final Method phone=owners.getReturnType().getDeclaredMethod("getPhoneCall");phone.setAccessible(true);
            Method send=service.getDeclaredMethod("b",telephony,Boolean.TYPE);
            Method opened=listener.getDeclaredMethod("onAudioInputDeviceOpen");
            Method closed=listener.getDeclaredMethod("onAudioInputDeviceClose");
            Method ended=listener.getDeclaredMethod("onSessionFinalized",transport);
            if(drop==null)throw new IllegalStateException("Drop key missing");
            final CarPlayCallKey policy=new CarPlayCallKey();
            Bridge.hookMethod(opened,new MethodHook(){@Override protected void beforeHookedMethod(Param p){policy.inputOpened();}});
            Bridge.hookMethod(closed,new MethodHook(){@Override protected void beforeHookedMethod(Param p){policy.inputClosed();}});
            Bridge.hookMethod(ended,new MethodHook(){@Override protected void beforeHookedMethod(Param p){policy.sessionEnded();}});
            Bridge.hookMethod(send,new MethodHook(){@Override protected void beforeHookedMethod(Param p){
                try{
                    if(!mod.enabled()||p.args==null||p.args.length!=2||!(p.args[0] instanceof Enum)||!(p.args[1] instanceof Boolean))return;
                    boolean down=(Boolean)p.args[1];
                    boolean held=false;
                    Object owner=owners.invoke(p.thisObject);
                    if(owner!=null)held=((Integer)phone.invoke(owner))==1;
                    if(policy.dropInstead(((Enum<?>)p.args[0]).name(),down,held)){
                        p.args[0]=drop;
                        if(down)android.util.Log.i("CustomSplitCallKey","call key ends the CarPlay call");
                    }
                }catch(Exception | LinkageError ignored){}
            }});
            installed=true;mod.log("CarPlay call key ready");
        }catch(Exception | LinkageError e){mod.log("CarPlay call key unavailable: "+e);}
    }
    private static Object constant(Class<?> type,String name){
        Object[] all=type.getEnumConstants();if(all==null)return null;
        for(Object o:all)if(name.equals(((Enum<?>)o).name()))return o;
        return null;
    }
}
