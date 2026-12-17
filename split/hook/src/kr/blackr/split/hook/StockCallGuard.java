package kr.blackr.split.hook;
import java.lang.reflect.Field;
/** Fail open to stock if the platform call state cannot be determined. */
public final class StockCallGuard {
 private final Class<?> owner;
 public StockCallGuard(Class<?> owner){this.owner=owner;}
 public boolean stockRequired(){
  try {
   if(owner==null)return true;
   Field instance=owner.getDeclaredField("nG"), status=owner.getDeclaredField("mCallStatus");
   if(!java.lang.reflect.Modifier.isStatic(instance.getModifiers())||status.getType()!=Integer.TYPE)return true;
   instance.setAccessible(true);status.setAccessible(true);Object home=instance.get(null);if(home==null||!owner.isInstance(home))return true;
   return status.getInt(home)!=0;
  }catch(Exception e){return true;}catch(LinkageError e){return true;}
 }
}
