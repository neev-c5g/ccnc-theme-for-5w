package kr.blackr.split.core;
/** Pure transition policy: one boot check and one close for a departure from navigation. */
public final class PanelAutoClosePolicy {
 private boolean bootChecked, lastWasNavigation, departureHandled;
 /** Called once for each process lifetime. `newBoot` comes from a persistent boot-id comparison. */
 public boolean onBoot(boolean newBoot,boolean open,boolean stockPriority){if(bootChecked)return false;bootChecked=true;return newBoot&&open&&!stockPriority;}
 /** Unknown/transient foregrounds do not change navigation history or trigger a close. */
 public boolean onForeground(Boolean navigation,boolean open,boolean stockPriority){
  if(navigation==null)return false;
  if(navigation.booleanValue()){lastWasNavigation=true;departureHandled=false;return false;}
  if(lastWasNavigation&&!departureHandled){departureHandled=true;lastWasNavigation=false;return open&&!stockPriority;}
  lastWasNavigation=false;return false;
 }
}
