package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import com.mobis.splitscreen.right.q;
import com.mobis.splitscreen.right.r.i;

/** Exercises real identity checks and lease/surface coordination with synthetic views. */
public final class MediaOffNoticeCandidateTest {
 static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
 public static void main(String[] args){
  Context c=new Context();Handler ui=new Handler();
  FrameLayout window=new FrameLayout(c);window.layout(0,0,644,720);window.setRectOriginForTest(1276,0);
  window.setLayoutParams(new WindowManager.LayoutParams(644,720,2046,1276,0));
  FrameLayout host=new FrameLayout(c);host.layout(0,0,640,720);host.setRectOriginForTest(1280,0);
  host.setId(c.getResources().getIdentifier("osd_view","id","com.mobis.splitscreen.right"));
  View stock=new View(c);stock.layout(0,0,640,720);stock.setRectOriginForTest(1280,0);host.addView(stock);window.addView(host);
  Drawable background=new Drawable();host.setBackground(background);
  q owner=new q();i osd=new i();owner.owner=osd;owner.va=stock;osd.view=stock;
  MediaOffNoticeCandidate candidate=new MediaOffNoticeCandidate(ui);
  candidate.update(false,true,owner,window,0,635,true,false,0xff20242b);
  check(host.getOverlay().current==null && stock.getAlpha()==1f,"default disabled keeps stock");
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  View card=host.getOverlay().current;
  check(card!=null && stock.getAlpha()==1f && host.getBackground()==background,"before rendered frame stock remains");
  card.setRectOriginForTest(1292,12);card.drawForTest();ui.drain();
  check(stock.getAlpha()==0f && host.getBackground()==null,"only verified OEM OSD is hidden after full frame");
  candidate.update(true,false,owner,window,0,635,true,false,0xff20242b);
  check(stock.getAlpha()==1f && host.getBackground()==background && host.getOverlay().current==null,"priority screen restores stock");
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  card=host.getOverlay().current;card.setRectOriginForTest(1292,12);card.drawForTest();ui.drain();
  check(stock.getAlpha()==0f,"replacement begins after priority clears");
  osd.showing=false;
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  check(stock.getAlpha()==1f && host.getBackground()==background && host.getOverlay().current==null,"OSD end restores stock");
  osd.showing=true;
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  card=host.getOverlay().current;card.setRectOriginForTest(1292,12);card.drawForTest();ui.drain();
  candidate.update(true,true,owner,window,76,635,true,false,0xff20242b);
  check(stock.getAlpha()==1f && host.getOverlay().current==null,"geometry change restores stock");
  candidate.update(true,true,owner,window,76,635,true,false,0xff20242b);
  check(host.getOverlay().current==null,"no repeated attempts while same OSD is alive");
  candidate.clear();
  // Android 4: getLocationOnScreen is absolute while visible rects are local
  // to the 644px OSD window. This is the exact real-vehicle observation.
  window.setRectOriginForTest(0,0);window.setScreenLocationForTest(1276,0);
  host.setRectOriginForTest(4,0);host.setScreenLocationForTest(1280,0);
  stock.setRectOriginForTest(4,0);stock.setScreenLocationForTest(1280,0);
  owner.va=null;owner.vb=stock;
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  card=host.getOverlay().current;
  check(card!=null,"window-local visible rect with absolute screen coordinates identifies OEM OSD");
  card.setRectOriginForTest(16,12);card.drawForTest();ui.drain();
  check(stock.getAlpha()==0f,"window-local visible card replaces stock only after draw");
  candidate.clear();check(stock.getAlpha()==1f,"window-local replacement restores stock");
  // A local-looking rectangle must not hide a window at the wrong screen position.
  host.setScreenLocationForTest(1279,0);
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  check(host.getOverlay().current==null,"wrong host screen location rejected");
  host.setScreenLocationForTest(1280,0);
  stock.setScreenLocationForTest(1279,0);
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  check(host.getOverlay().current==null,"wrong content screen location rejected");
  stock.setScreenLocationForTest(1280,0);
  window.setScreenLocationForTest(1275,0);
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  check(host.getOverlay().current==null,"wrong window screen location rejected");
  window.setScreenLocationForTest(1276,0);
  host.setVisibleWidthForTest(639);
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  check(host.getOverlay().current==null,"partially clipped host rejected");host.setVisibleWidthForTest(640);
  stock.setRectOriginForTest(1280,0);
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  check(host.getOverlay().current==null,"mixed window and screen rect conventions rejected");stock.setRectOriginForTest(4,0);
  candidate.clear();
  owner.mView=stock;owner.va=null;owner.vb=null;osd.view=stock;
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  check(host.getOverlay().current==null && stock.getAlpha()==1f,"ordinary user widget is never an OSD candidate");
  owner.va=stock;
  View unrelated=new View(c);osd.view=unrelated;
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  check(host.getOverlay().current==null && stock.getAlpha()==1f,"other OSD is never hidden");
  osd.view=stock;host.addView(new View(c));
  candidate.update(true,true,owner,window,0,635,true,false,0xff20242b);
  check(host.getOverlay().current==null && stock.getAlpha()==1f,"shared host is not altered");
  System.out.println("MediaOffNoticeCandidate tests passed");
 }
}
