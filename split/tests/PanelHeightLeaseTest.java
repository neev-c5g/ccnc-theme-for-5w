package kr.blackr.split.hook;
import android.content.Context;
import android.view.View;
import android.view.WindowManager;
import android.view.ViewGroup;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=19,manifest=Config.NONE)
public class PanelHeightLeaseTest {
 static class FakeWM implements WindowManager {
  int updates; boolean failNext; public void addView(View v,ViewGroup.LayoutParams p){} public void removeView(View v){} public void removeViewImmediate(View v){} public android.view.Display getDefaultDisplay(){return null;}
  public void updateViewLayout(View v,ViewGroup.LayoutParams p){updates++;if(failNext){failNext=false;throw new IllegalStateException();}v.setLayoutParams(p);}
 }
 private View panel(){View v=new View(RuntimeEnvironment.getApplication()); WindowManager.LayoutParams p=new WindowManager.LayoutParams();p.type=2045;p.x=1276;p.y=0;p.width=644;p.height=720;v.setLayoutParams(p);v.layout(0,0,644,720);return v;}
 @Test public void restoresOriginalGeometry(){FakeWM wm=new FakeWM();View v=panel();PanelHeightLease lease=new PanelHeightLease(wm);assertTrue(lease.acquire(v,635));assertEquals(635,v.getLayoutParams().height);assertTrue(lease.release());assertEquals(720,v.getLayoutParams().height);assertEquals(2,wm.updates);}
 @Test public void neverOverwritesNewStockGeometry(){FakeWM wm=new FakeWM();View v=panel();PanelHeightLease lease=new PanelHeightLease(wm);assertTrue(lease.acquire(v,635));WindowManager.LayoutParams changed=(WindowManager.LayoutParams)v.getLayoutParams();changed.height=700;v.setLayoutParams(changed);assertFalse(lease.release());assertEquals(700,v.getLayoutParams().height);}
 @Test public void preservesStockUpdatesToOtherWindowFields(){FakeWM wm=new FakeWM();View v=panel();PanelHeightLease lease=new PanelHeightLease(wm);assertTrue(lease.acquire(v,635));WindowManager.LayoutParams changed=(WindowManager.LayoutParams)v.getLayoutParams();changed.alpha=0.5f;v.setLayoutParams(changed);assertTrue(lease.release());assertEquals(720,v.getLayoutParams().height);assertEquals(0.5f,((WindowManager.LayoutParams)v.getLayoutParams()).alpha,0.01f);}
 @Test public void retriesAfterRestoreFailure(){FakeWM wm=new FakeWM();View v=panel();PanelHeightLease lease=new PanelHeightLease(wm);assertTrue(lease.acquire(v,635));wm.failNext=true;assertFalse(lease.release());assertEquals(635,v.getLayoutParams().height);assertTrue(lease.release());assertEquals(720,v.getLayoutParams().height);}
 @Test public void restoresMatchParentHeight(){FakeWM wm=new FakeWM();View v=panel();WindowManager.LayoutParams params=(WindowManager.LayoutParams)v.getLayoutParams();params.height=-1;v.setLayoutParams(params);PanelHeightLease lease=new PanelHeightLease(wm);assertTrue(lease.acquire(v,635));assertEquals(635,v.getLayoutParams().height);assertTrue(lease.release());assertEquals(-1,v.getLayoutParams().height);}
 @Test public void alignsTopAndRestoresOriginalGravity(){FakeWM wm=new FakeWM();View v=panel();WindowManager.LayoutParams original=(WindowManager.LayoutParams)v.getLayoutParams();original.gravity=android.view.Gravity.LEFT;v.setLayoutParams(original);PanelHeightLease lease=new PanelHeightLease(wm);assertTrue(lease.acquire(v,635));assertEquals(android.view.Gravity.TOP,((WindowManager.LayoutParams)v.getLayoutParams()).gravity & android.view.Gravity.VERTICAL_GRAVITY_MASK);assertTrue(lease.release());assertEquals(android.view.Gravity.LEFT,((WindowManager.LayoutParams)v.getLayoutParams()).gravity);}
 @Test public void rejectsUnexpectedWindow(){FakeWM wm=new FakeWM();View v=panel();assertFalse(new PanelHeightLease(wm).acquire(v,600));assertEquals(0,wm.updates);}
}
