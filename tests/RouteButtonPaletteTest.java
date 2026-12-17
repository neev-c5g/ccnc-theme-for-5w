package dev.neev.ccnc_media;
public final class RouteButtonPaletteTest {
 private static double luminance(int c){
  double[] w={.2126,.7152,.0722};double value=0;
  for(int i=0;i<3;i++){double v=((c>>(16-8*i))&255)/255.;value+=w[i]*(v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4));}
  return value;
 }
 public static void main(String[] args){
  for(int red=0;red<=255;red+=17)for(int green=0;green<=255;green+=17)for(int blue=0;blue<=255;blue+=17){
   int custom=0xff000000|(red<<16)|(green<<8)|blue;
   int circle=RouteButtonPalette.circle(true,false,custom),ink=RouteButtonPalette.ink(circle);
   double a=luminance(circle),b=luminance(ink),contrast=(Math.max(a,b)+.05)/(Math.min(a,b)+.05);
   if(contrast<4.5)throw new AssertionError("circle contrast for "+Integer.toHexString(custom)+": "+contrast);
   if(circle==RouteButtonPalette.inset(custom))throw new AssertionError("circle must differ from capsule");
   int overlay=RouteButtonPalette.pressTint(ink),alpha=overlay>>>24;
   int pressed=0xff000000;
   for(int shift:new int[]{16,8,0}){
    int c=(circle>>shift)&255,o=(overlay>>shift)&255;
    pressed|=Math.round((c*(255-alpha)+o*alpha)/255f)<<shift;
   }
   double p=luminance(pressed),pc=(Math.max(p,b)+.05)/(Math.min(p,b)+.05);
   if(pc<4.5)throw new AssertionError("pressed contrast for "+Integer.toHexString(custom)+": "+pc);
  }
  if(RouteButtonPalette.ink(RouteButtonPalette.circle(true,true,0))!=0xff121619)throw new AssertionError("5W light icon must be dark");
  if(RouteButtonPalette.ink(RouteButtonPalette.circle(false,false,0))!=0xffffffff)throw new AssertionError("dark icon must be light");
  System.out.println("PASS: route circle palette contrast and light/dark presets");
 }
}
