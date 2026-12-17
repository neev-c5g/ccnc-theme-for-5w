package kr.blackr.split.core;

/** Coordinates a temporary phone takeover. Calls must be serialized on the UI thread. */
public final class IncomingCallCoordinator {
 public interface Host {
  boolean isPanelOpen();
  /** Open if needed and display phone; return true only after the view is ready. */
  boolean showPhone(boolean openPanel);
  /** Suppress only the stock incoming popup. */
  boolean suppressStockPopup();
  void restoreStockPopup();
  void restorePreviousPage();
  void closePanel();
 }
 private final Host host;
 private boolean owned,opened;
 public IncomingCallCoordinator(Host host){if(host==null)throw new IllegalArgumentException();this.host=host;}
 /** Unknown is not proof of termination. Controls/data must be validated before ready=true. */
 public void update(PhoneState.Kind state,boolean ready){
  if(!ready){release(true);return;}
  if(state==PhoneState.Kind.INCOMING||state==PhoneState.Kind.ACTIVE){
   if(owned)return;
   boolean wasOpen=host.isPanelOpen();
   if(!host.showPhone(!wasOpen)){host.restoreStockPopup();if(wasOpen)host.restorePreviousPage();else host.closePanel();return;}
   if(!host.suppressStockPopup()){
    host.restoreStockPopup();if(wasOpen)host.restorePreviousPage();else host.closePanel();return;
   }
   owned=true;opened=!wasOpen;
  }else if(state==PhoneState.Kind.IDLE){release(false);}
 }
 public void release(boolean stockNeeded){
  if(!owned)return;
  boolean close=opened;owned=false;opened=false;
  if(stockNeeded)host.restoreStockPopup();
  if(close)host.closePanel();else host.restorePreviousPage();
 }
 public boolean isOwned(){return owned;}
}
