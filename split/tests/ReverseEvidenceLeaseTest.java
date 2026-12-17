package kr.blackr.split.hook;

public final class ReverseEvidenceLeaseTest {
 static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 public static void main(String[] args){
  ReverseEvidenceLease evidence=new ReverseEvidenceLease();
  check(!evidence.confirmedForward(1000)&&!evidence.confirmedReverse(1000),"unknown at boot");
  check(evidence.accept(11,1,1000,1000,true,false),"forward callback received");
  check(evidence.confirmedForward(2200)&&!evidence.confirmedForward(2201),"only actual fresh callback confirms forward");
  check(!evidence.accept(11,1,1100,1100,true,false),"sequence replay denied");
  check(evidence.accept(11,2,1100,1100,true,true)&&evidence.confirmedReverse(1100),"reverse callback observed");
  check(!evidence.confirmedForward(1100),"reverse cannot count as forward");
  check(evidence.accept(11,3,1200,1200,false,false)&&!evidence.confirmedForward(1200),"disabled producer is unknown");
  check(!evidence.accept(11,4,1202,1201,true,false),"future clock rejected");
  check(!evidence.accept(11,4,1,2000,true,false),"stale evidence rejected");
  check(evidence.accept(22,1,1300,1300,true,false),"new producer session may report");
  check(!evidence.accept(11,4,1400,1400,true,false),"retired session cannot replay");
  evidence.clear();check(!evidence.confirmedForward(1300),"clear resets knowledge");
  System.out.println("Reverse evidence lease tests passed");
 }
}
