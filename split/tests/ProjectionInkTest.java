package kr.blackr.split.media;

import dev.neev.ccnc_media.RouteButtonPalette;

public final class ProjectionInkTest {
 private static double luminance(int c){
  double[] w={.2126,.7152,.0722};double v=0;
  for(int i=0;i<3;i++){
   double x=((c>>(16-8*i))&255)/255.;
   v+=w[i]*(x<=.04045?x/12.92:Math.pow((x+.055)/1.055,2.4));
  }
  return v;
 }
 public static void main(String[] args){
  for(int r=0;r<=255;r+=17)for(int g=0;g<=255;g+=17)for(int b=0;b<=255;b+=17){
   int bg=0xff000000|(r<<16)|(g<<8)|b,ink=ProjectionInk.forBackground(bg);
   if(ink!=RouteButtonPalette.ink(bg))throw new AssertionError("theme mismatch");
   double a=luminance(bg),v=luminance(ink);
   if((Math.max(a,v)+.05)/(Math.min(a,v)+.05)<4.5)throw new AssertionError("insufficient projection contrast");
  }
  if(ProjectionInk.forBackground(0xff50616d)!=0xffffffff)throw new AssertionError("ccNC light mark must stay white");
  if(ProjectionInk.forBackground(0xff20242b)!=0xffffffff)throw new AssertionError("ccNC dark mark must stay white");
  if(ProjectionInk.forBackground(0xff808080)==0xffffffff)throw new AssertionError("mid-gray mark must not be white");
  System.out.println("ProjectionInkTest passed");
 }
}
