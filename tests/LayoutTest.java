package dev.neev.ccnc_media;
public class LayoutTest {
 static void check(boolean condition){if(!condition)throw new AssertionError();}
 public static void main(String[] a) {
  GuidanceProxy.set(false);
  BottomBarLayout.setCompact(true);
  BottomBarLayout.Result compact=BottomBarLayout.resolve(1920,720,240,false,null);
  check(compact.row.left==0 && compact.row.right==1920 && compact.row.top==635 && compact.row.bottom==720);
  check(compact.artwork.left==1450 && compact.artwork.right==1535);
  BottomBarLayout.setCompact(false);
  check(BottomBarLayout.resolve(1920,720,240,false,BottomBarLayout.provisionalGuidanceButton(false)).row.right==1920);
  BottomBarLayout.Result split=BottomBarLayout.resolve(1280,720,240,true,null);
  check(split.row.left==0 && split.row.right==1280 && split.artwork.left==966);
  check(BottomBarLayout.resolve(1024,720,240,false,null)==null);
  System.out.println("PASS: idle, unknown, guidance, split and unsupported geometry");
 }
}
