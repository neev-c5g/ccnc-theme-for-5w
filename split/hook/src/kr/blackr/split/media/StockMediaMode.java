package kr.blackr.split.media;
import android.content.Context;
import android.os.IBinder;
import java.lang.reflect.Method;
/** Off-main-thread vehicle mode probe. Unknown on missing or unexpected APIs. */
public final class StockMediaMode {
 public static final class Sample { public final int mode;public final Boolean disabled;public Sample(int mode,Boolean disabled){this.mode=mode;this.disabled=disabled;} }
 private StockMediaMode(){}
 public static Sample read(Context context){return new Sample(mode(context),avDisabled(context));}
 private static int mode(Context context){try{
  if(context==null)return -1;ClassLoader loader=context.getClassLoader();
  Class<?> sm=Class.forName("android.os.ServiceManager");Object obj=sm.getMethod("checkService",String.class).invoke(null,"com.hkmc.micom.mode");
  if(!(obj instanceof IBinder))return -1;IBinder binder=(IBinder)obj;
  if(!binder.isBinderAlive()||!"com.hkmc.mode.IModeManager".equals(binder.getInterfaceDescriptor()))return -1;
  Class<?> stub=Class.forName("com.hkmc.mode.IModeManager$Stub",false,loader);Object service=stub.getMethod("asInterface",IBinder.class).invoke(null,binder);
  Class<?> api=Class.forName("com.hkmc.mode.IModeManager",false,loader);if(service==null)return -1;Method m=api.getMethod("getCurrentMode");if(m.getReturnType()!=Integer.TYPE)return -1;
  return ((Integer)m.invoke(service)).intValue();
 }catch(Exception e){return -1;}catch(LinkageError e){return -1;}}
 private static Boolean avDisabled(Context context){try{
  if(context==null)return null;Class<?> cls=Class.forName("com.hkmc.power.MicomPowerManager",false,context.getClassLoader());Object obj=cls.getConstructor(Context.class).newInstance(context);Method m=cls.getMethod("isAvDisabled");
  if(m.getReturnType()!=Boolean.TYPE)return null;return (Boolean)m.invoke(obj);
 }catch(Exception e){return null;}catch(LinkageError e){return null;}}
}
