package dev.neev.ccnc_media;
import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
/** Covers the exposed seven-pixel stock button edge without moving the 85px ccNC bar. */
final class MapPointEdgeCover {
 private final View anchor;
 private final WindowManager wm;
 private View cover;
 private int width,color=0xff26343e;
 private String lastGeometry;
 MapPointEdgeCover(View anchor){this.anchor=anchor;wm=(WindowManager)anchor.getContext().getSystemService(Context.WINDOW_SERVICE);}
 void color(int value){color=value;if(cover!=null)cover.setBackgroundColor(value);}
 void sync(boolean visible,MapPointActions.Row row){
  if(!visible||!anchor.isAttachedToWindow()||!anchor.isShown()||wm==null){clear();return;}
  try{
   // Some Gen5W firmware reports getGlobalVisibleRect relative to its
   // window, even for an overlay. Use screen coordinates for the boundary;
   // the visible rect is only evidence that some part is actually shown.
   Rect r=new Rect();boolean shown=anchor.getGlobalVisibleRect(r);
   int[] position=new int[2];anchor.getLocationOnScreen(position);
   String geometry=shown?("visible="+r.left+","+r.top+","+r.right+","+r.bottom
           +" screen="+position[0]+","+position[1]+" size="+anchor.getWidth()+","+anchor.getHeight()):"unavailable";
   if(!geometry.equals(lastGeometry)){lastGeometry=geometry;android.util.Log.i("CcncMapEdge","anchor "+geometry);}
   if(!shown||r.isEmpty()||r.bottom-r.top!=85||position[0]!=0||position[1]!=635||anchor.getHeight()!=85){clear();return;}
   DisplayMetrics m=new DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(m);
   int split=Settings.System.getInt(anchor.getContext().getContentResolver(),"split_screen_status",-1);
   int desired=MapPointEdgeGeometry.width(m.widthPixels,m.heightPixels,split,row==null?0:row.width);
   if(desired==0){clear();return;}
   if(cover!=null&&desired==width)return;
   clear();View v=new View(anchor.getContext());v.setBackgroundColor(color);
   // Consume the covered strip so an invisible OEM button cannot activate beneath it.
   v.setOnTouchListener((View ignored,MotionEvent event)->true);
   WindowManager.LayoutParams p=new WindowManager.LayoutParams(desired,MapPointEdgeGeometry.BOTTOM-MapPointEdgeGeometry.TOP,
      WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
      |WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
   p.gravity=Gravity.TOP|Gravity.LEFT;p.x=0;p.y=MapPointEdgeGeometry.TOP;p.setTitle("ccNC map action edge");
   wm.addView(v,p);cover=v;width=desired;android.util.Log.i("CcncMapEdge","cover x=0 y=628 width="+desired+" height=7");
  }catch(RuntimeException ignored){clear();}
 }
 void clear(){if(cover!=null)try{wm.removeView(cover);}catch(RuntimeException ignored){}cover=null;width=0;}
}
