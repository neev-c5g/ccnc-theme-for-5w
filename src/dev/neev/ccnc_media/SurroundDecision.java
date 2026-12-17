package dev.neev.ccnc_media;

/** Policy only. Vehicle signals must be established by the caller. */
final class SurroundDecision {
 enum Gear { UNKNOWN, PARK, REVERSE, NEUTRAL, DRIVE }
 enum Signal { UNKNOWN, OFF, ON }
 enum Content { WAIT, DRIVING_MESSAGE, FRONT_VIDEO, DRIVING_VIDEO, STOCK_REVERSE, STOCK_FULLSCREEN }
 enum Panel { NONE, OPEN_AUTOMATIC, CLOSE_AUTOMATIC }
 static final class Input {
  Gear gear=Gear.UNKNOWN; Signal front=Signal.UNKNOWN; Signal panelOpen=Signal.UNKNOWN;
  boolean frontView,drivingView,videoValid,manualWidget,autoOwned,fullscreenRequested;
  int speed=-1;
 }
 static final class Result {
  final Content content; final Panel panel;
  Result(Content content,Panel panel){this.content=content;this.panel=panel;}
 }
 private SurroundDecision(){}
 static Result resolve(Input in) {
  if(in==null)return new Result(Content.WAIT,Panel.NONE);
  if(in.gear==Gear.REVERSE)return new Result(Content.STOCK_REVERSE,Panel.NONE);
  if(in.fullscreenRequested)return new Result(Content.STOCK_FULLSCREEN,Panel.NONE);
  // Unknown gear or sensor values must not move a panel or select video.
  if(in.gear==Gear.UNKNOWN)return new Result(Content.WAIT,Panel.NONE);
  if(in.front==Signal.UNKNOWN) return new Result(
    in.gear==Gear.PARK && in.manualWidget?Content.DRIVING_MESSAGE:Content.WAIT,Panel.NONE);
  boolean front=(in.gear==Gear.DRIVE || in.gear==Gear.NEUTRAL) && in.front==Signal.ON;
  Panel panel=Panel.NONE;
  if(front && !in.autoOwned && in.panelOpen==Signal.OFF)panel=Panel.OPEN_AUTOMATIC;
  else if(!front && in.autoOwned)panel=Panel.CLOSE_AUTOMATIC;
  if(front)return new Result(in.frontView && in.videoValid?Content.FRONT_VIDEO:Content.WAIT,panel);
  if(!in.manualWidget)return new Result(Content.WAIT,panel);
  if(in.gear==Gear.PARK || (in.gear==Gear.DRIVE && in.speed>=0 && in.speed<10))
   return new Result(Content.DRIVING_MESSAGE,panel);
  if(in.gear==Gear.DRIVE && in.speed>=10 && in.drivingView && in.videoValid)
   return new Result(Content.DRIVING_VIDEO,panel);
  return new Result(Content.WAIT,panel);
 }
}
