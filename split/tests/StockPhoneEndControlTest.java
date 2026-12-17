package kr.blackr.split.hook;
import com.hkmc.splitaidl.ISplitBtPhoneListener;import org.junit.Test;import static org.junit.Assert.*;
public class StockPhoneEndControlTest {
 public static class Base {public ISplitBtPhoneListener listener;}
 public static class Home extends Base {static Home nG;private int mCallStatus;public void ah(int command){listener.onDoCommand(command);}}
 @Test public void onlyInvokesEndForAnActiveCallWithAStockListener(){final int[] observed={-1};Home h=new Home();Home.nG=h;StockPhoneEndControl c=new StockPhoneEndControl(Home.class);h.mCallStatus=2;assertFalse(c.endActiveCall());h.listener=new ISplitBtPhoneListener(){public void onDoCommand(int command){observed[0]=command;}};h.mCallStatus=4;assertFalse(c.endActiveCall());h.mCallStatus=0;assertFalse(c.endActiveCall());assertEquals(-1,observed[0]);h.mCallStatus=2;assertTrue(c.endActiveCall());assertEquals(0,observed[0]);Home.nG=null;assertFalse(c.endActiveCall());}
}
