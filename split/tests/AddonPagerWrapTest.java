package kr.blackr.split.addons;
import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import java.util.Collections;

/** Exercises the real pager against lightweight host stubs; not an Android runtime test. */
public final class AddonPagerWrapTest {
 private static void check(boolean v){if(!v)throw new AssertionError();}
 public static void main(String[] args){
  Context c=new Context();FrameLayout host=new FrameLayout(c);
  View clock=new View(c),media=new View(c),climate=new View(c);
  clock.setTag("clock");media.setTag("media");climate.setTag("climate");
  final int[] page={0,0};
  AddonPager p=new AddonPager(c,host,new AddonPager.Listener(){
   public void onPage(int current,int count,String title){page[0]=current;page[1]=count;}
   public void onStatus(String text){}
  });
  p.addExtraPage(clock,"clock");p.addExtraPage(media,"media");p.addExtraPage(climate,"climate");
  check(!p.move(1));p.setVisible(true);check(host.getChildAt(0)==clock && page[0]==1 && page[1]==3);
  check(p.move(-1) && host.getChildAt(0)==climate && page[0]==3);
  check("builtin:climate".equals(p.selectedKey()));
  check(p.move(1) && host.getChildAt(0)==clock && page[0]==1);
  check(p.move(1) && host.getChildAt(0)==media && page[0]==2);
  p.setPages(Collections.<AddonDiscovery.Addon>emptyList());check(host.getChildAt(0)==media);
  p.setVisible(false);check(!p.move(1));p.setVisible(true);check(host.getChildAt(0)==media);
  p.close();check(host.getChildCount()==0);
  AddonPager single=new AddonPager(c,host,new AddonPager.Listener(){public void onPage(int a,int b,String t){} public void onStatus(String s){}});
  single.addExtraPage(clock,"");single.setVisible(true);check(!single.move(1));check(!single.move(-1));single.close();
  System.out.println("AddonPagerWrapTest passed");
 }
}
