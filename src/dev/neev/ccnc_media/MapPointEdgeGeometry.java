package dev.neev.ccnc_media;
/** Physical 1920x720 stock-map button edge; never extend into an open panel. */
final class MapPointEdgeGeometry {
 static final int TOP=628, BOTTOM=635;
 static int width(int screenWidth,int screenHeight,int split,int detectedWidth){
  if(screenWidth!=1920||screenHeight!=720)return 0;
  if(split==0&&(detectedWidth==0||detectedWidth==1920))return 1920;
  if(split==1&&(detectedWidth==0||detectedWidth==1280))return 1276;
  return 0;
 }
 private MapPointEdgeGeometry(){}
}
