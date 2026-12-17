package kr.blackr.split.hook;
import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=19,manifest=Config.NONE)
public class StockRevealTest {
 @Test public void revealsStockAndRestoresCustomWithoutRemovingStock(){Context c=RuntimeEnvironment.getApplication();FrameLayout root=new FrameLayout(c);root.layout(0,0,644,720);View stock=new View(c),content=new View(c);root.addView(stock);StockPanelCover cover=new StockPanelCover();assertTrue(cover.attach(root,content,new StockPanelCover.Listener(){public void close(){}}));assertTrue(cover.showStock());assertTrue(cover.showingStock());assertEquals(View.GONE,((View)content.getParent()).getVisibility());assertSame(root,stock.getParent());cover.showCustom();assertFalse(cover.showingStock());assertEquals(View.VISIBLE,((View)content.getParent()).getVisibility());cover.release();assertEquals(1,root.getChildCount());assertSame(stock,root.getChildAt(0));}
}
