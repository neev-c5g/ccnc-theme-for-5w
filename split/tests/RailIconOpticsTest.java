package kr.blackr.split.climate;

import org.junit.Test;
import static org.junit.Assert.*;

public class RailIconOpticsTest {
    @Test public void centresVisibleInkRatherThanTransparentBitmapMargins(){
        int[] pixels=new int[8];
        pixels[5]=0xff000000;pixels[6]=0xff000000;
        // Width 8: source ink centre 6, bitmap centre 4; scaled 32px.
        assertEquals(-8f,RailIconOptics.horizontalOffset(pixels,8,1,32),0.001f);
    }
    @Test public void emptyMaskAndInvalidDimensionsAreHarmless(){
        assertEquals(0f,RailIconOptics.horizontalOffset(new int[8],8,1,32),0f);
        assertEquals(0f,RailIconOptics.horizontalOffset(new int[1],8,1,32),0f);
    }
    @Test public void sharpensWithoutChangingTransparencyOrOverflow(){
        assertEquals(0,RailIconOptics.sharpenAlpha(0,false));
        assertEquals(135,RailIconOptics.sharpenAlpha(100,false));
        assertEquals(180,RailIconOptics.sharpenAlpha(100,true));
        assertEquals(255,RailIconOptics.sharpenAlpha(255,true));
    }
}
