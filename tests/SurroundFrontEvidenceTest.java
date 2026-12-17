package dev.neev.ccnc_media;
public final class SurroundFrontEvidenceTest {
 private static void check(boolean x){if(!x)throw new AssertionError();}
 public static void main(String[] args){
  SurroundFrontEvidence e=new SurroundFrontEvidence();
  e.view(3,1000);check(!e.candidate());
  e.warning(10,1,1100);e.view(3,1550);check(e.candidate());
  e.warning(10,0,2000);check(!e.candidate());
  e.warning(10,1,3000);e.view(3,4501);check(!e.candidate());
  e.warning(10,1,5000);e.view(3,4999);check(!e.candidate());
  e.warning(10,1,6000);e.view(3,6100);check(e.candidate());
  e.view(1,6200);check(!e.candidate());
  e.view(3,6250);check(!e.candidate());
  e.warning(10,2,6300);e.view(3,6400);check(!e.candidate());
  e.warning(10,1,6500);e.view(3,6600);e.reset();check(!e.candidate());
  System.out.println("surround front evidence checks passed");
 }
}
