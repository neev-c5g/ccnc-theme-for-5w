package kr.blackr.split.core;
import org.junit.Test;
import static org.junit.Assert.*;
public class MediaPresentationTest {
 @Test public void liveThemeBarReplacesOnlyBottom(){assertEquals(MediaPresentation.Display.THEME_BAR,MediaPresentation.resolve(MediaPresentation.Choice.BOTTOM,true,true,true));assertEquals(MediaPresentation.Display.PAGE,MediaPresentation.resolve(MediaPresentation.Choice.PAGE,true,true,true));}
 @Test public void staleAbsentOrHiddenThemeNeverSuppressesOwnBottom(){assertEquals(MediaPresentation.Display.BOTTOM,MediaPresentation.resolve(MediaPresentation.Choice.BOTTOM,true,false,true));assertEquals(MediaPresentation.Display.BOTTOM,MediaPresentation.resolve(MediaPresentation.Choice.BOTTOM,true,true,false));assertEquals(MediaPresentation.Display.BOTTOM,MediaPresentation.resolve(MediaPresentation.Choice.BOTTOM,false,true,true));}
 @Test public void disabledRemainsHidden(){assertEquals(MediaPresentation.Display.HIDDEN,MediaPresentation.resolve(MediaPresentation.Choice.HIDDEN,true,true,true));}
}
