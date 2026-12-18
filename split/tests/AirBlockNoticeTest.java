package kr.blackr.split.hook;
import android.content.Context;import android.os.*;import android.view.View;import android.widget.FrameLayout;import java.util.concurrent.*;
public final class AirBlockNoticeTest {
 /** The card is its own window: the test window manager records what is attached. */
 static final class Wm implements android.view.WindowManager {
  View current;
  public void addView(View view,android.view.ViewGroup.LayoutParams p){current=view;}
  public void removeViewImmediate(View view){if(current==view)current=null;}
  View card(){return current==null?null:((android.view.ViewGroup)current).getChildAt(0);}
 }
 static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
 static Bundle request(long id,long deadline,ResultReceiver reply){Bundle b=new Bundle();b.putLong("id",id);b.putLong("expires",deadline);b.putString("text",AirBlockNotice.TEXT);b.putParcelable("reply",reply);return b;}
 public static void main(String[] args)throws Exception{
  Context c=new Context();final Wm root=new Wm();c.setWindowForTest(root);Handler h=new Handler();final boolean[] ready={true};
  final BluetoothConnectionNotice.Layout layout=new BluetoothConnectionNotice.Layout(0,635,true,false);
  AirBlockNotice n=new AirBlockNotice(h,c,()->ready[0]?layout:null);
  CountDownLatch ack=new CountDownLatch(1);final long[] response={0};ResultReceiver r=new ResultReceiver(null){protected void onReceiveResult(int code,Bundle b){response[0]=b.getLong("id",0);ack.countDown();}};
  Bundle req=request(11,1300,r);n.receive(1,req);View card=root.card();check(card!=null,"card exists");check(ack.getCount()==1,"not acknowledged before draw");
  card.setVisibleWidthForTest(16);card.drawForTest();h.drain();check(ack.getCount()==1,"a sliding sliver must not hide the OEM notice");
  card.setVisibleWidthForTest(180);card.drawForTest();h.drain();check(ack.await(1,TimeUnit.SECONDS)&&response[0]==11,"readable frame acknowledgement has request id");
  Bundle cancel=new Bundle();cancel.putLong("id",11);n.receive(2,cancel);check(root.card()==null,"cancel removes card");
  ready[0]=false;n.receive(1,request(12,1300,r));check(root.card()==null,"unavailable host falls back");ready[0]=true;
  n.receive(1,request(13,999,r));check(root.card()==null,"expired request ignored");
  n.receive(1,request(14,1300,r));card=root.card();ready[0]=false;card.drawForTest();h.drain();check(root.card()==null,"priority loss clears before ack");
  ready[0]=true;Bundle wrong=request(15,1300,r);wrong.putString("text","전화 알림");n.receive(1,wrong);check(root.card()==null,"unrelated notification ignored");
  n.receive(1,request(16,1300,r));card=root.card();SystemClock.now=1300;card.drawForTest();h.drain();check(root.card()==null,"expiry before draw falls back");
  SystemClock.now=1000;String[] texts={AirBlockNotice.TEXT,AirBlockNotice.TUNNEL,AirBlockNotice.TUNNEL_WINDOWS,AirBlockNotice.SMART_VENT,AirBlockNotice.AIR_BLOCK_WINDOWS,AirBlockNotice.WASHER};
  for(int i=0;i<texts.length;i++){
   Bundle notice=request(20+i,1300,r);notice.putString("text",texts[i]);n.receive(1,notice);
   android.widget.LinearLayout body=(android.widget.LinearLayout)root.card();
   check(body!=null,"supported stock notice displayed");
   check(texts[i].contentEquals(((android.widget.TextView)((android.view.ViewGroup)body.getChildAt(1)).getChildAt(1)).getText()),"stock notice text preserved");
   n.clear();
  }
  check(!AirBlockNotice.supports(AirBlockNotice.TUNNEL+" "),"partial match is rejected");
  System.out.println("AirBlockNotice tests passed");
 }
}
