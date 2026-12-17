package kr.blackr.split.hook;

import android.view.View;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=19, manifest=Config.NONE)
public class OpeningDrawObserverTest {
    @Test public void observesOnlyTheCurrentWindowAndDoesNotDuplicateListeners() {
        View first=new View(RuntimeEnvironment.getApplication());
        View second=new View(RuntimeEnvironment.getApplication());
        final int[] calls={0};
        OpeningDrawObserver observer=new OpeningDrawObserver(()->{calls[0]++;return true;});
        observer.bind(first);observer.bind(first);
        first.getViewTreeObserver().dispatchOnPreDraw();assertEquals(1,calls[0]);
        observer.bind(second);
        first.getViewTreeObserver().dispatchOnPreDraw();assertEquals(1,calls[0]);
        second.getViewTreeObserver().dispatchOnPreDraw();assertEquals(2,calls[0]);
        observer.clear();
        second.getViewTreeObserver().dispatchOnPreDraw();assertEquals(2,calls[0]);
    }
    @Test public void observerFailureDoesNotCancelStockDrawing() {
        OpeningDrawObserver observer=new OpeningDrawObserver(()->{throw new IllegalStateException();});
        assertTrue(observer.onPreDraw());
    }
    @Test public void attachedCoverGetsOneLayoutPassBeforeDraw() {
        final int[] calls={0};
        OpeningDrawObserver observer=new OpeningDrawObserver(()->++calls[0]>1);
        assertFalse(observer.onPreDraw());
        assertTrue(observer.onPreDraw());
    }
}
