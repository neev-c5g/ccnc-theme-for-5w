package kr.blackr.split.hook;

import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.view.ViewParent;
import android.view.WindowManager;
import android.content.Context;
import android.widget.TextView;
import android.widget.CheckBox;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Candidate adapter for the existing phone-process popup. Not exposed to other processes. */
public final class StockIncomingActions {
 public enum Action { ANSWER, REJECT, HOLD, PRIVACY }
 private final Class<?> owner;
 private View hidden;private WindowManager hiddenManager;private WindowManager.LayoutParams hiddenParams;private int originalBits;private int originalVisibility;
 private static final int INPUT_FLAGS=WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
 private static final int OWNED_FLAGS=INPUT_FLAGS|WindowManager.LayoutParams.FLAG_DIM_BEHIND;
 private long provisionalUntil;
 public StockIncomingActions(Class<?> owner){this.owner=owner;}
 /** Invoke only after an explicit user action, on the phone process UI thread. */
 public boolean invoke(Action action,int observedCallState){
  if(action==null||observedCallState!=4||Looper.myLooper()!=Looper.getMainLooper())return false;
  try{View decor=activeDecor();if(decor==null)return false;View button=findAvailable(decor,action);return button!=null&&button.performClick();}catch(RuntimeException ignored){return false;}catch(LinkageError ignored){return false;}
 }
 /** Read-only capabilities; bit order follows Action. No phone data is returned. */
 public int capabilities(){
  if(Looper.myLooper()!=Looper.getMainLooper())return 0;
  try{View decor=activeDecor();if(decor==null)return 0;int mask=0;for(Action action:Action.values())if(findAvailable(decor,action)!=null)mask|=1<<action.ordinal();return mask;}catch(RuntimeException ignored){return 0;}catch(LinkageError ignored){return 0;}
 }
 /** Only mirror caller text the stock popup itself has chosen to show. */
 public String displayedCaller(){
  if(Looper.myLooper()!=Looper.getMainLooper())return "";
  try{View decor=activeDecor();if(decor==null)return "";for(String name:new String[]{"name","number","onlyNumber"}){int id=decor.getResources().getIdentifier(name,"id","com.hkmc.bluetooth");View candidate=id==0?null:decor.findViewById(id);if(candidate instanceof TextView&&visiblePath(candidate,decor)){CharSequence raw=((TextView)candidate).getText();String value=raw==null?"":raw.toString().trim();if(!value.isEmpty()&&value.length()<=80)return value;}}return "";}catch(RuntimeException ignored){return "";}catch(LinkageError ignored){return "";}
 }
 public int privacyState(){
  if(Looper.myLooper()!=Looper.getMainLooper())return -1;
  try{View decor=activeDecor();if(decor==null||findAvailable(decor,Action.PRIVACY)==null)return -1;Field current=owner.getDeclaredField("vs"),checkbox=owner.getDeclaredField("iu");current.setAccessible(true);checkbox.setAccessible(true);Object value=checkbox.get(current.get(null));return value instanceof CheckBox?(((CheckBox)value).isChecked()?1:0):-1;}catch(Exception ignored){return -1;}catch(LinkageError ignored){return -1;}
 }
 /** Identity stays inside the phone process and is never sent to the provider. */
 public Object popupIdentity(){try{if(Looper.myLooper()!=Looper.getMainLooper()||activeDecor()==null)return null;Field current=owner.getDeclaredField("vs");current.setAccessible(true);return current.get(null);}catch(Exception ignored){return null;}catch(LinkageError ignored){return null;}}
 /** Must be called on the phone UI thread. Restore only the flags this method owns. */
 public boolean setHidden(boolean hide){
  if(Looper.myLooper()!=Looper.getMainLooper())return false;
  if(!hide)return restore();
  if(hidden!=null){boolean attached=hidden.isAttachedToWindow();if(attached)provisionalUntil=0;return attached;}
  View decor=activeDecor();if(decor==null||!(decor.getLayoutParams() instanceof WindowManager.LayoutParams))return false;
  WindowManager manager=(WindowManager)decor.getContext().getSystemService(Context.WINDOW_SERVICE);if(manager==null)return false;
  WindowManager.LayoutParams params=(WindowManager.LayoutParams)decor.getLayoutParams();
  originalBits=params.flags&OWNED_FLAGS;originalVisibility=decor.getVisibility();hidden=decor;hiddenManager=manager;hiddenParams=params;
  try{params.flags=(params.flags|INPUT_FLAGS)&~WindowManager.LayoutParams.FLAG_DIM_BEHIND;manager.updateViewLayout(decor,params);decor.setVisibility(View.INVISIBLE);return true;}catch(RuntimeException e){restore();return false;}
 }
 /** Called before the stock popup is attached, only with a fresh custom-host heartbeat. */
 public boolean preHide(Object instance){
  if(Looper.myLooper()!=Looper.getMainLooper()||hidden!=null||owner==null||instance==null||!owner.isInstance(instance))return false;
  try{Field current=owner.getDeclaredField("vs"),window=owner.getDeclaredField("mWindow"),callManager=owner.getDeclaredField("aP");current.setAccessible(true);window.setAccessible(true);callManager.setAccessible(true);if(current.get(null)!=instance)return false;Object manager=callManager.get(instance);if(manager==null)return false;Method ringing=manager.getClass().getMethod("bq",Integer.TYPE);ringing.setAccessible(true);if(ringing.getReturnType()!=Boolean.TYPE||(!Boolean.TRUE.equals(ringing.invoke(manager,4))&&!Boolean.TRUE.equals(ringing.invoke(manager,5))))return false;
   Window w=(Window)window.get(instance);if(w==null)return false;View decor=w.getDecorView();if(decor==null||decor.isAttachedToWindow())return false;WindowManager wm=(WindowManager)decor.getContext().getSystemService(Context.WINDOW_SERVICE);WindowManager.LayoutParams attrs=w.getAttributes();if(wm==null||attrs==null)return false;originalBits=attrs.flags&OWNED_FLAGS;originalVisibility=decor.getVisibility();hidden=decor;hiddenManager=wm;hiddenParams=attrs;provisionalUntil=android.os.SystemClock.elapsedRealtime()+2000;attrs.flags|=INPUT_FLAGS;decor.setVisibility(View.INVISIBLE);return true;
  }catch(Exception e){restore();return false;}catch(LinkageError e){restore();return false;}
 }
 public boolean provisional(){return hidden!=null&&provisionalUntil>0&&android.os.SystemClock.elapsedRealtime()<provisionalUntil;}
 public void afterAttach(){if(hidden==null||provisionalUntil==0||!hidden.isAttachedToWindow())return;try{originalBits=(originalBits&~WindowManager.LayoutParams.FLAG_DIM_BEHIND)|(hiddenParams.flags&WindowManager.LayoutParams.FLAG_DIM_BEHIND);hiddenParams.flags=(hiddenParams.flags|INPUT_FLAGS)&~WindowManager.LayoutParams.FLAG_DIM_BEHIND;hiddenManager.updateViewLayout(hidden,hiddenParams);}catch(RuntimeException e){restore();}}
 public void expireProvisional(){if(hidden!=null&&provisionalUntil>0&&android.os.SystemClock.elapsedRealtime()>=provisionalUntil)restore();}
 private boolean restore(){View decor=hidden;WindowManager manager=hiddenManager;WindowManager.LayoutParams params=hiddenParams;if(decor==null)return true;try{decor.setVisibility(originalVisibility);params.flags=(params.flags&~OWNED_FLAGS)|originalBits;if(decor.isAttachedToWindow())manager.updateViewLayout(decor,params);hidden=null;hiddenManager=null;hiddenParams=null;provisionalUntil=0;return true;}catch(RuntimeException ignored){return false;}}
 private View findAvailable(View decor,Action action){
  for(String name:names(action)){int id=decor.getResources().getIdentifier(name,"id","com.hkmc.bluetooth");if(id==0)continue;View button=decor.findViewById(id);if(available(button,decor))return button;}return null;
 }
 private View activeDecor(){
  try{
   if(owner==null||!"com.android.phone.utils.ab".equals(owner.getName()))return null;
   Field current=owner.getDeclaredField("vs"),alive=owner.getDeclaredField("hA"),window=owner.getDeclaredField("mWindow"),callManager=owner.getDeclaredField("aP");
   if(!Modifier.isStatic(current.getModifiers())||alive.getType()!=Boolean.TYPE||!Window.class.isAssignableFrom(window.getType()))return null;
   current.setAccessible(true);alive.setAccessible(true);window.setAccessible(true);callManager.setAccessible(true);Object instance=current.get(null);
   if(instance==null||!owner.isInstance(instance)||!alive.getBoolean(instance))return null;
   Object manager=callManager.get(instance);if(manager==null)return null;Method ringing=manager.getClass().getMethod("bq",Integer.TYPE);if(ringing.getReturnType()!=Boolean.TYPE)return null;ringing.setAccessible(true);if(!Boolean.TRUE.equals(ringing.invoke(manager,4))&&!Boolean.TRUE.equals(ringing.invoke(manager,5)))return null;
   Window w=(Window)window.get(instance);if(w==null)return null;View decor=w.peekDecorView();return decor!=null&&decor.isAttachedToWindow()?decor:null;
  }catch(Exception ignored){return null;}catch(LinkageError ignored){return null;}
 }

 /** The decor may be hidden by our takeover; every descendant must itself be visible. */
 static boolean available(View button,View decor){
  if(button==null||decor==null||!button.isEnabled()||!button.hasOnClickListeners())return false;
  return visiblePath(button,decor);
 }
 static boolean visiblePath(View button,View decor){
  if(button==null||decor==null)return false;
  View current=button;
  while(current!=decor){
   if(current.getVisibility()!=View.VISIBLE||current.getAlpha()<=0f||!current.isEnabled())return false;
   ViewParent parent=current.getParent();if(!(parent instanceof View))return false;current=(View)parent;
  }
  return true;
 }
 private static String[] names(Action action){
  switch(action){
   case ANSWER:return new String[]{"answerButton","answerButton_iphone_connected"};
   case REJECT:return new String[]{"rejectButton","rejectButton2","rejectButton_iphone_connected"};
   case HOLD:return new String[]{"holdButton","holdButton2","holdButton_iphone_connected"};
   case PRIVACY:return new String[]{"privacyCheckboxLayout"};
   default:return new String[0];
  }
 }
}
