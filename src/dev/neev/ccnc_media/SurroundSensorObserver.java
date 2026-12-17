package dev.neev.ccnc_media;

import android.os.SystemClock;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Records an unverified front-warning correlation; never sends commands. */
final class SurroundSensorObserver {
 private static final SurroundFrontEvidence evidence=new SurroundFrontEvidence();
 private static boolean installed;
 private SurroundSensorObserver(){}
 static void disable(){evidence.reset();ReverseEvidenceObserver.disable();}
 static synchronized void install(final ModContext mod,LoadedApp app){
  if(installed || app==null || !"com.hkmc.system.app.rearcamera".equals(app.packageName))return;
  try {
   Class<?> warningClass=Class.forName("com.hkmc.system.app.rearcamera.services.N",false,app.classLoader);
   Class<?> avmClass=Class.forName("com.hkmc.system.app.rearcamera.services.J",false,app.classLoader);
   Class<?> reverseClass=Class.forName("com.hkmc.system.app.rearcamera.services.x",false,app.classLoader);
   Method warning=warningClass.getDeclaredMethod("onVehicleWarningStatus",int.class,int.class);
   Method avm=avmClass.getDeclaredMethod("onAvmStatus",int.class,int.class,int.class,int.class);
   Method reverse=reverseClass.getDeclaredMethod("onReverseStatus",boolean.class);
   if(Modifier.isStatic(warning.getModifiers()) || warning.getReturnType()!=Void.TYPE
    || Modifier.isStatic(avm.getModifiers()) || avm.getReturnType()!=Void.TYPE
    || Modifier.isStatic(reverse.getModifiers()) || reverse.getReturnType()!=Void.TYPE)return;
   warning.setAccessible(true);avm.setAccessible(true);reverse.setAccessible(true);installed=true;
   ReverseEvidenceObserver.install(mod,app);
   Bridge.hookMethod(reverse,new MethodHook(){@Override protected void beforeHookedMethod(Param p){
    if(p.args!=null && p.args.length==1 && p.args[0] instanceof Boolean){
     boolean value=(Boolean)p.args[0];SurroundHooks.reverseChanged(value);
     ReverseEvidenceObserver.observed(value);
    }
   }});
   Bridge.hookMethod(warning,new MethodHook(){@Override protected void afterHookedMethod(Param p){
    if(!mod.enabled() || p.hasThrowable() || p.args==null || p.args.length!=2
       || !(p.args[0] instanceof Integer) || !(p.args[1] instanceof Integer))return;
    evidence.warning((Integer)p.args[0],(Integer)p.args[1],SystemClock.elapsedRealtime());
   }});
   Bridge.hookMethod(avm,new MethodHook(){@Override protected void afterHookedMethod(Param p){
    if(!mod.enabled() || p.hasThrowable() || p.args==null || p.args.length!=4 || !(p.args[0] instanceof Integer))return;
    SurroundHooks.cameraMode((Integer)p.args[0]);
    evidence.view((Integer)p.args[0],SystemClock.elapsedRealtime());
   }});
  } catch(Exception e){mod.log("surround sensor observation unavailable");}
  catch(LinkageError e){mod.log("surround sensor observation unavailable");}
 }
}
