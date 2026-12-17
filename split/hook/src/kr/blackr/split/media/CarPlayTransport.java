package kr.blackr.split.media;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Reflection adapter for the pinned 5W DiPO build; execute only in its own process. */
final class CarPlayTransport {
 private final Method service,active,powerOff,mode,owners,currentMode,pendingIvr,telematics,siriFocus,phone,callStatus,speech,pause,play;
 private final Field playing;
 CarPlayTransport(ClassLoader loader) throws Exception {
  Class<?> d=Class.forName("com.daudio.app.dipo.service.DipoService",false,loader);
  service=method(d,"bC");active=method(d,"er");powerOff=method(d,"isPowerOff");
  mode=method(d,"fL");owners=method(d,"fM");
  currentMode=mode.getReturnType().getMethod("getCurrentMode");
  pendingIvr=method(d,"fX");telematics=method(d,"cN");siriFocus=method(d,"ch");
  callStatus=method(owners.getReturnType(),"getCallStatus");phone=method(owners.getReturnType(),"getPhoneCall");speech=method(owners.getReturnType(),"getSpeech");
  pause=method(d,"pause");play=method(d,"k",boolean.class);playing=d.getDeclaredField("go");playing.setAccessible(true);
 }
 private static Method method(Class<?> owner,String name,Class<?>... args)throws Exception {Method m=owner.getDeclaredMethod(name,args);m.setAccessible(true);return m;}
 boolean toggle() throws Exception {
  Object s=service.invoke(null);if(s==null || !(Boolean)active.invoke(s) || (Boolean)powerOff.invoke(s)
   || (Boolean)pendingIvr.invoke(s) || (Boolean)telematics.invoke(s) || (Boolean)siriFocus.invoke(s))return false;
  Object m=mode.invoke(s),owner=owners.invoke(s);
  if(m==null||owner==null||((Integer)currentMode.invoke(m))!=115||((Integer)callStatus.invoke(owner))!=0
   ||((Integer)phone.invoke(owner))==1||((Integer)speech.invoke(owner))==1)return false;
  if(playing.getBoolean(s))pause.invoke(s);else play.invoke(s,true);
  return true;
 }
}
