package kr.blackr.split.hook;

import android.os.Handler;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Observes the stock split phone update without suppressing the stock call UI. */
public final class StockPhoneFeed {
 public interface Listener { void onUpdate(int state,String name,String number,long duration); }
 private final Handler ui; private final Listener listener;
 private boolean installed; private volatile boolean active; private long generation;
 private long callToken;private int lastStatus=-1;private String lastNumber="";
 public StockPhoneFeed(Handler ui,Listener listener){if(ui==null||listener==null)throw new IllegalArgumentException();this.ui=ui;this.listener=listener;}
 public synchronized boolean start(ClassLoader loader){
  if(installed){active=true;generation++;return true;}
  try{
   Class<?> type=Class.forName("com.hkmc.splitaidl.BtPhoneSplitStatus",false,loader);
   Class<?> owner=Class.forName("com.mobis.splitscreen.right.SplitScreenHome",false,loader);
   final Field state=field(type,"mCallStatus",Integer.TYPE), name=field(type,"mPrimaryName",String.class), number=field(type,"mPrimaryNumber",String.class), duration=field(type,"mDuration",Long.TYPE);
   Method method=owner.getDeclaredMethod("a",type);if(method.getReturnType()!=Void.TYPE)return false;method.setAccessible(true);
   active=true;generation++;
   Bridge.hookMethod(method,new MethodHook(){@Override protected void beforeHookedMethod(Param param){
    try{if(!active||param.args==null||param.args.length!=1||param.args[0]==null)return;
     Object item=param.args[0];final int value=state.getInt(item);final String n=(String)name.get(item),p=(String)number.get(item);final long elapsed=duration.getLong(item),run;
     synchronized(StockPhoneFeed.this){if(!active)return;String current=p==null?"":p.trim();if(value!=lastStatus&&(value==2||lastStatus==2))callToken++;else if(value==2&&!lastNumber.isEmpty()&&!current.isEmpty()&&!lastNumber.equals(current))callToken++;if(value==2&&!current.isEmpty())lastNumber=current;else if(value!=2)lastNumber="";lastStatus=value;run=generation;}
     ui.post(new Runnable(){public void run(){synchronized(StockPhoneFeed.this){if(active&&run==generation)listener.onUpdate(value,n,p,elapsed);}}});
    }catch(Exception ignored){}catch(LinkageError ignored){}
   }});installed=true;return true;
  }catch(Exception ignored){active=false;return false;}catch(LinkageError ignored){active=false;return false;}
 }
 private static Field field(Class<?> type,String name,Class<?> expected)throws Exception{Field f=type.getDeclaredField(name);if(f.getType()!=expected)throw new NoSuchFieldException(name);f.setAccessible(true);return f;}
 public synchronized long activeCallToken(){return active&&lastStatus==2?callToken:0;}
 public synchronized void stop(){active=false;generation++;lastStatus=-1;lastNumber="";callToken++;}
}
