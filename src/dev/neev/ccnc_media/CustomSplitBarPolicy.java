package dev.neev.ccnc_media;
final class CustomSplitBarPolicy {
 private CustomSplitBarPolicy(){}
 static boolean preserve(int splitState,boolean hostActive,boolean configured,boolean rightPanel,int contentWidth){
  return splitState==1&&hostActive&&configured&&rightPanel&&contentWidth==1920;
 }
 static boolean holdOpening(int splitState,boolean hostActive,boolean configured,long opened,long now){
  return splitState==1&&!hostActive&&configured&&opened>0&&now>=opened&&now-opened<1500L;
 }
}
