package dev.neev.ccnc_media;

public final class AirNoticeGateTest {
 private static void yes(boolean value){if(!value)throw new AssertionError();}
 private static void no(boolean value){yes(!value);}
 public static void main(String[] args){
  yes(AirNoticeGate.matches(0,AirNoticeGate.TEXT));
  no(AirNoticeGate.matches(1,AirNoticeGate.TEXT));no(AirNoticeGate.matches(0,null));
  no(AirNoticeGate.matches(0,AirNoticeGate.TEXT+" "));no(AirNoticeGate.matches(0,"전화가 왔습니다."));
  yes(AirNoticeGate.suppress(42,42,1000,1100,1300,9,9,true));
  no(AirNoticeGate.suppress(42,0,1000,1100,1300,9,9,true));
  no(AirNoticeGate.suppress(42,41,1000,1100,1300,9,9,true));
  no(AirNoticeGate.suppress(42,42,1000,1300,1300,9,9,true));
  no(AirNoticeGate.suppress(42,42,1000,999,1300,9,9,true));
  no(AirNoticeGate.suppress(42,42,1000,1100,1300,9,10,true));
  no(AirNoticeGate.suppress(42,42,1000,1100,1300,9,9,false));
  System.out.println("AirNoticeGate tests passed");
 }
}
