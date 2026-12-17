package dev.neev.ccnc_media;
import android.content.Context;import android.provider.Settings;import android.view.*;
public final class MapPointEdgeCoverTest {
 static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
 public static void main(String[] a){
  Context c=new Context();View anchor=new View(c);MapPointEdgeCover cover=new MapPointEdgeCover(anchor);
  cover.sync(false,null);check(c.wm.added==null,"hidden until recognized");
  cover.sync(true,null);check(c.wm.added!=null,"pending cover visible");
  check(c.wm.params.width==1920&&c.wm.params.height==7&&c.wm.params.y==628,"closed-panel geometry");
  check((c.wm.params.flags&WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)==0,"intercepts hidden stock buttons");
  check(c.wm.added.touch.onTouch(c.wm.added,new MotionEvent()),"touch consumed");
  View old=c.wm.added;cover.color(0xff123456);check(old.color==0xff123456,"current palette propagated");
  Settings.System.split=1;cover.sync(true,new MapPointActions.Row(1280));check(c.wm.added!=old&&c.wm.params.width==1276,"split leaves panel unobstructed");
  cover.sync(true,new MapPointActions.Row(1920));check(c.wm.added==null,"contradictory viewport releases cover");
  Settings.System.split=-1;cover.sync(true,null);check(c.wm.added==null,"unknown split state releases cover");
  Settings.System.split=0;cover.sync(true,new MapPointActions.Row(1920));anchor.shown=false;cover.sync(true,null);check(c.wm.added==null,"hidden anchor releases cover");
  anchor.shown=true;anchor.screenY=634;cover.sync(true,null);check(c.wm.added==null,"unexpected bar boundary releases cover");
  anchor.screenY=635;anchor.height=84;cover.sync(true,null);check(c.wm.added==null,"unexpected bar height releases cover");anchor.height=85;anchor.bottom=84;cover.sync(true,null);check(c.wm.added==null,"partially clipped anchor releases cover");anchor.bottom=85;cover.sync(true,null);check(c.wm.added!=null,"window-relative rect accepted with screen position");cover.clear();check(c.wm.added==null,"detach removes cover");
  System.out.println("MapPointEdgeCover tests passed");
 }
}
