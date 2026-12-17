package dev.neev.ccnc_media;
public final class SurroundDecisionTest {
 private static void check(boolean x){if(!x)throw new AssertionError();}
 public static void main(String[] args){
  SurroundDecision.Input i=new SurroundDecision.Input();
  check(SurroundDecision.resolve(i).panel==SurroundDecision.Panel.NONE);
  i.gear=SurroundDecision.Gear.DRIVE;i.front=SurroundDecision.Signal.ON;i.panelOpen=SurroundDecision.Signal.OFF;
  SurroundDecision.Result r=SurroundDecision.resolve(i);
  check(r.panel==SurroundDecision.Panel.OPEN_AUTOMATIC && r.content==SurroundDecision.Content.WAIT);
  i.frontView=true;i.videoValid=true;r=SurroundDecision.resolve(i);check(r.content==SurroundDecision.Content.FRONT_VIDEO);
  i.gear=SurroundDecision.Gear.NEUTRAL;check(SurroundDecision.resolve(i).content==SurroundDecision.Content.FRONT_VIDEO);
  i.fullscreenRequested=true;check(SurroundDecision.resolve(i).content==SurroundDecision.Content.STOCK_FULLSCREEN);
  i.gear=SurroundDecision.Gear.REVERSE;check(SurroundDecision.resolve(i).content==SurroundDecision.Content.STOCK_REVERSE);
  i.gear=SurroundDecision.Gear.DRIVE;i.fullscreenRequested=false;i.front=SurroundDecision.Signal.OFF;i.autoOwned=true;
  check(SurroundDecision.resolve(i).panel==SurroundDecision.Panel.CLOSE_AUTOMATIC);
  i.autoOwned=false;i.manualWidget=true;i.speed=9;check(SurroundDecision.resolve(i).content==SurroundDecision.Content.DRIVING_MESSAGE);
  i.speed=10;i.drivingView=true;check(SurroundDecision.resolve(i).content==SurroundDecision.Content.DRIVING_VIDEO);
  i.front=SurroundDecision.Signal.UNKNOWN;check(SurroundDecision.resolve(i).content==SurroundDecision.Content.WAIT);
  i.gear=SurroundDecision.Gear.PARK;check(SurroundDecision.resolve(i).content==SurroundDecision.Content.DRIVING_MESSAGE);
  System.out.println("surround display decision checks passed");
 }
}
