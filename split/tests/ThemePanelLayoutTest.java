package kr.blackr.split.core;
import org.junit.Test;
import static org.junit.Assert.*;
public class ThemePanelLayoutTest {
 @Test public void reservesSpaceOnlyForAvailableVerifiedBar(){assertEquals(ThemePanelLayout.Mode.RESERVE_THEME_BAR,ThemePanelLayout.choose(true,true,true,false));assertEquals(ThemePanelLayout.Mode.CENTERED,ThemePanelLayout.choose(true,false,true,false));assertEquals(ThemePanelLayout.Mode.CENTERED,ThemePanelLayout.choose(true,true,false,false));assertEquals(ThemePanelLayout.Mode.CENTERED,ThemePanelLayout.choose(false,true,true,false));assertEquals(ThemePanelLayout.Mode.CENTERED,ThemePanelLayout.choose(true,true,true,true));}
}
