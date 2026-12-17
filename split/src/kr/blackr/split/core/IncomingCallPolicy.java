package kr.blackr.split.core;

/** Plans phone takeover; caller must verify every requested operation before suppressing stock UI. */
public final class IncomingCallPolicy {
 public enum Action { NONE, OPEN_AND_SHOW, SHOW_PHONE, RESTORE_PAGE, CLOSE_PANEL, RESTORE_STOCK }
 private boolean inCall, openedForCall;
 /** stockReady means the custom view, state source and required controls were verified available. */
 public Action update(PhoneState.Kind kind,boolean panelOpen,boolean stockReady){
  if(!stockReady){if(inCall){inCall=false;openedForCall=false;return Action.RESTORE_STOCK;}return Action.NONE;}
  if(kind==PhoneState.Kind.INCOMING||kind==PhoneState.Kind.ACTIVE){
   if(inCall)return Action.NONE;
   inCall=true;openedForCall=!panelOpen;return panelOpen?Action.SHOW_PHONE:Action.OPEN_AND_SHOW;
  }
  if(kind==PhoneState.Kind.IDLE&&inCall){boolean close=openedForCall;inCall=false;openedForCall=false;return close?Action.CLOSE_PANEL:Action.RESTORE_PAGE;}
  return Action.NONE;
 }
}
