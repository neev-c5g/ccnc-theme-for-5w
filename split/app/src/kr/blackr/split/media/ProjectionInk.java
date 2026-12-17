package kr.blackr.split.media;

/** Same contrast rule as the ccNC theme; independent of Android resources. */
public final class ProjectionInk {
 private ProjectionInk() {}
 public static int forBackground(int color) {
  double luminance=0;
  double[] weight={.2126,.7152,.0722};
  for(int i=0;i<3;i++){
   double v=((color>>(16-8*i))&255)/255.;
   luminance+=weight[i]*(v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4));
  }
  final double dark=.00772604141432793; // #121619
  if((luminance+.05)/(dark+.05)>=4.5)return 0xff121619;
  if(1.05/(luminance+.05)>=4.5)return 0xffffffff;
  return 0xff000000;
 }
}
