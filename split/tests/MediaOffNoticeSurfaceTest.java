package kr.blackr.split.hook;
import android.content.Context;import android.os.Handler;import android.view.View;import android.widget.FrameLayout;import kr.blackr.split.media.MediaCard;
public final class MediaOffNoticeSurfaceTest {
 static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
 public static void main(String[] args){
  Context context=new Context();Handler handler=new Handler();FrameLayout root=new FrameLayout(context);root.layout(0,0,640,720);root.setRectOriginForTest(1280,0);
  MediaOffNoticeSurface surface=new MediaOffNoticeSurface(root,handler,76,635,true,true,0xff123456);
  int[] frames={0};check(surface.attach(()->frames[0]++),"attach");
  View overlay=root.getOverlay().current;check(overlay instanceof FrameLayout,"card in OSD host");
  overlay.setRectOriginForTest(1292,12);
  check(overlay.getLeft()==12 && overlay.getTop()==12 && overlay.getRight()==552 && overlay.getBottom()==623,"rounded panel and rail geometry");
  MediaCard card=(MediaCard)((FrameLayout)overlay).getChildAt(0);
  check(card.off&&card.light&&card.color==0xff123456,"uses the same configured MediaCard in Off mode");
  overlay.setVisibleWidthForTest(16);overlay.drawForTest();handler.drain();check(!surface.isReadable(),"sliding sliver is not readable");
  overlay.setVisibleWidthForTest(150);overlay.drawForTest();handler.drain();check(!surface.isReadable()&&frames[0]==2,"partly visible card does not hide stock");
  overlay.setVisibleWidthForTest(overlay.getWidth());overlay.setTranslationX(2);check(!surface.isReadable(),"moving card does not hide stock");
  overlay.setTranslationX(0);overlay.setAlpha(0);check(!surface.isReadable(),"transparent card does not hide stock");
  overlay.setAlpha(1);root.setAlpha(0);check(!surface.isReadable(),"transparent host does not hide stock");
  root.setAlpha(1);overlay.setShownOverrideForTest(false);overlay.drawForTest();handler.drain();check(surface.isReadable()&&frames[0]==3,"attached overlay may be visible even when isShown is false");
  int previousInvalidations=overlay.invalidationsForTest();overlay.animate().finish();check(overlay.invalidationsForTest()>previousInvalidations,"animation end requests a settled frame");
  root.setRectOriginForTest(1279,0);check(!surface.isReadable(),"shifted host is not reliable");root.setRectOriginForTest(1280,0);
  surface.remove();check(root.getOverlay().current==null&&!surface.isReadable(),"remove cleans up");
  root.layout(0,0,639,720);check(!surface.attach(()->{}),"unexpected host geometry keeps stock");
  System.out.println("MediaOffNoticeSurface tests passed");
 }
}
