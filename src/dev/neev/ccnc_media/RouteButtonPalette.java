package dev.neev.ccnc_media;

/** Colors for the two circular route shortcuts; no Android dependencies. */
public final class RouteButtonPalette {
 private RouteButtonPalette() {}
 public static int circle(boolean light, boolean fiveW, int custom) {
  if (custom == 0) return fiveW ? (light ? 0xffc6cbcb : 0xff4a4b4c) : 0xff485969;
  int base=inset(custom);
  boolean bright=ink(base)!=0xffffffff;
  return mix(base,bright ? 0xff000000 : 0xffffffff,.16f);
 }
 public static int inset(int color) {
  return rgb(Math.round(((color>>16)&255)*.84f),Math.round(((color>>8)&255)*.84f),Math.round((color&255)*.84f));
 }
 public static int ink(int color) {
  double l=0;double[] weights={.2126,.7152,.0722};
  for(int i=0;i<3;i++) { double v=((color>>(16-8*i))&255)/255.; l+=weights[i]*(v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4)); }
  // Preserve the normal dark ink when it has enough contrast. For the
  // narrow mid-tone band where neither that ink nor white reaches 4.5:1,
  // pure black remains legible.
  final double dark=.00772604141432793; // relative luminance of #121619
  if ((l+.05)/(dark+.05)>=4.5) return 0xff121619;
  if (1.05/(l+.05)>=4.5) return 0xffffffff;
  return 0xff000000;
 }
 static int pressTint(int ink) {
  // Move the button surface away from its icon color when pressed so the
  // feedback does not make the symbol harder to see.
  return ink==0xffffffff || ink==0xfff3f4f1 ? 0x44000000 : 0x44ffffff;
 }
 private static int mix(int a,int b,float amount) {
  return rgb(Math.round(((a>>16)&255)*(1-amount)+((b>>16)&255)*amount),
             Math.round(((a>>8)&255)*(1-amount)+((b>>8)&255)*amount),
             Math.round((a&255)*(1-amount)+(b&255)*amount));
 }
 private static int rgb(int r,int g,int b) {return 0xff000000|(r<<16)|(g<<8)|b;}
}
