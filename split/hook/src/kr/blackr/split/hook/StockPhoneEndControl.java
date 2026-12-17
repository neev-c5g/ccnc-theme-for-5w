package kr.blackr.split.hook;
import java.lang.reflect.Field;import java.lang.reflect.Method;import java.lang.reflect.Modifier;
/** Uses the stock split phone listener; only command 0 (end call) is allowed. */
public final class StockPhoneEndControl {
 private final Class<?> owner;public StockPhoneEndControl(Class<?> owner){this.owner=owner;}
 private Object activeTarget()throws Exception{
  if(owner==null)return null;Field singleton=owner.getDeclaredField("nG"),status=owner.getDeclaredField("mCallStatus");if(!Modifier.isStatic(singleton.getModifiers())||status.getType()!=Integer.TYPE)return null;singleton.setAccessible(true);status.setAccessible(true);Object target=singleton.get(null);if(target==null||!owner.isInstance(target)||status.getInt(target)!=2)return null;
  Field listener=null;for(Class<?> c=owner;c!=null;c=c.getSuperclass())for(Field f:c.getDeclaredFields())if("com.hkmc.splitaidl.ISplitBtPhoneListener".equals(f.getType().getName())){if(listener!=null)return null;listener=f;}if(listener==null)return null;listener.setAccessible(true);if(listener.get(target)==null)return null;Method end=owner.getMethod("ah",Integer.TYPE);return end.getReturnType()==Void.TYPE?target:null;
 }
 public boolean canEnd(){try{return activeTarget()!=null;}catch(Exception e){return false;}catch(LinkageError e){return false;}}
 /** Execute off the UI thread, only after a user press. */
 public boolean endActiveCall(){try{Object target=activeTarget();if(target==null)return false;owner.getMethod("ah",Integer.TYPE).invoke(target,0);return true;}catch(Exception e){return false;}catch(LinkageError e){return false;}}
}
