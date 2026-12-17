package kr.blackr.split.addons;
import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=19,manifest=Config.NONE)
public class PageSwipeFrameTest {
 static MotionEvent event(int action,float x,float y){return MotionEvent.obtain(0,1,action,x,y,0);}
 @Test public void verticalDragFollowsFingerAndRequestsNextPage(){Context c=RuntimeEnvironment.getApplication();PageSwipeFrame frame=new PageSwipeFrame(c);View child=new View(c);frame.addView(child);frame.layout(0,0,400,500);final int[] move={0};frame.setOnPage(new PageSwipeFrame.OnPage(){public boolean onMove(int d){move[0]=d;return true;}});MotionEvent down=event(0,100,300);frame.onInterceptTouchEvent(down);down.recycle();MotionEvent drag=event(2,100,200);assertTrue(frame.onInterceptTouchEvent(drag));assertEquals(-100f,child.getTranslationY(),0.01f);drag.recycle();MotionEvent up=event(1,100,150);frame.onTouchEvent(up);up.recycle();assertEquals(1,move[0]);}
 @Test public void horizontalMotionIsNotCaptured(){Context c=RuntimeEnvironment.getApplication();PageSwipeFrame f=new PageSwipeFrame(c);f.layout(0,0,400,500);MotionEvent d=event(0,100,200);f.onInterceptTouchEvent(d);d.recycle();MotionEvent m=event(2,250,205);assertFalse(f.onInterceptTouchEvent(m));m.recycle();}
}
