package dev.neev.ccnc_media;
public final class CustomSplitBarPolicyTest {
 public static void main(String[] args){
  if(!CustomSplitBarPolicy.preserve(1,true,true,true,1920))throw new AssertionError("active custom panel");
  if(CustomSplitBarPolicy.preserve(0,true,true,true,1920)||CustomSplitBarPolicy.preserve(-1,true,true,true,1920)||CustomSplitBarPolicy.preserve(1,false,true,true,1920)||CustomSplitBarPolicy.preserve(1,true,false,true,1920)||CustomSplitBarPolicy.preserve(1,true,true,false,1920)||CustomSplitBarPolicy.preserve(1,true,true,true,1280))throw new AssertionError("fail closed");
  if(!CustomSplitBarPolicy.holdOpening(1,false,true,100,500)||CustomSplitBarPolicy.holdOpening(1,false,true,100,1600)||CustomSplitBarPolicy.holdOpening(1,false,false,100,500)||CustomSplitBarPolicy.holdOpening(0,false,true,100,500)||CustomSplitBarPolicy.holdOpening(1,true,true,100,500))throw new AssertionError("bounded opening");
  System.out.println("PASS: custom split preserves original bar only in supported viewport");
 }
}
