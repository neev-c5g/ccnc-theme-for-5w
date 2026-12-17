package dev.neev.edge;

import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Observes selection only; never starts a camera or changes the panel. */
final class EdgeHandleSurroundSelection {
 private static final ComponentName PROVIDER = new ComponentName("dev.blackr.ccnc.shortcuts","dev.blackr.ccnc.shortcuts.SurroundWidget");
 private Field current; private Class<?> tagClass; private Method pageId; private Rect selected; private AppWidgetHostView selectedHost;
 void install(ClassLoader loader) {
  try {
   Class<?> slider=Class.forName("com.mobis.splitscreen.right.SlidingView",false,loader);
   current=slider.getDeclaredField("fx");current.setAccessible(true);
   tagClass=Class.forName("com.mobis.splitscreen.right.F",false,loader);
   pageId=tagClass.getDeclaredMethod("iO");pageId.setAccessible(true);
  } catch (Exception ignored) {current=null;tagClass=null;pageId=null;}
  catch (LinkageError ignored) {current=null;tagClass=null;pageId=null;}
 }
 void update(ViewGroup slider,boolean open) {
  selected=null;selectedHost=null;
  if (!open || slider==null || !slider.isShown() || current==null || tagClass==null || pageId==null) return;
  try {
   int index=current.getInt(null);
   if(index<0 || index>=slider.getChildCount())return;
   View child=slider.getChildAt(index); Object tag=child==null?null:child.getTag(0x7f090000);
   if (!tagClass.isInstance(tag))return;
   int id=((Integer)pageId.invoke(tag)).intValue();
   if(id==22) selected=find(child,id,0);
  } catch (Exception ignored) {} catch (LinkageError ignored) {}
 }
 Rect bounds() {return selected==null?null:new Rect(selected);}
 AppWidgetHostView host(){return selectedHost;}
 void clear(){selected=null;selectedHost=null;}
 private Rect find(View view,int id,int depth) {
  if(view==null || depth>32 || !view.isShown() || view.getAlpha()<=0f)return null;
  if(view instanceof AppWidgetHostView) {
   AppWidgetProviderInfo info=((AppWidgetHostView)view).getAppWidgetInfo(); Rect bounds=new Rect();
   boolean visible=view.getGlobalVisibleRect(bounds);
   if(visible && EdgeHandleSurroundGate.selected(true,id,info!=null && PROVIDER.equals(info.provider),
     view.getWidth(),view.getHeight(),bounds.width(),bounds.height())){selectedHost=(AppWidgetHostView)view;return bounds;}
  }
  if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){
   Rect bounds=find(group.getChildAt(i),id,depth+1);if(bounds!=null)return bounds;
  }}
  return null;
 }
}
