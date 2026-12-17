package kr.blackr.split.core;
/** An installed theme is not evidence that its bar can receive touches. */
public final class ThemePanelLayout {
 public enum Mode { CENTERED, RESERVE_THEME_BAR }
 private ThemePanelLayout(){}
 public static Mode choose(boolean installed,boolean barAvailable,boolean verifiedFreeRegion,boolean stockPriority){
  return installed&&barAvailable&&verifiedFreeRegion&&!stockPriority?Mode.RESERVE_THEME_BAR:Mode.CENTERED;
 }
}
