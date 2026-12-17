package dev.neev.ccnc_media;
public final class MapPointEdgeGeometryTest {
 private static void eq(int a,int b){if(a!=b)throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  eq(MapPointEdgeGeometry.TOP,628);eq(MapPointEdgeGeometry.BOTTOM,635);
  eq(MapPointEdgeGeometry.width(1920,720,0,0),1920);eq(MapPointEdgeGeometry.width(1920,720,0,1920),1920);
  eq(MapPointEdgeGeometry.width(1920,720,1,0),1276);eq(MapPointEdgeGeometry.width(1920,720,1,1280),1276);
  eq(MapPointEdgeGeometry.width(1920,720,0,1280),0);eq(MapPointEdgeGeometry.width(1920,720,1,1920),0);
  eq(MapPointEdgeGeometry.width(1920,720,-1,0),0);eq(MapPointEdgeGeometry.width(1280,720,0,0),0);
  eq(MapPointEdgeGeometry.width(1920,1080,0,1920),0);System.out.println("MapPointEdgeGeometry tests passed");
 }
}
