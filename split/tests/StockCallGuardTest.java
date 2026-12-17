package kr.blackr.split.hook;
import org.junit.Test;
import static org.junit.Assert.*;
public class StockCallGuardTest {
 static class Phone {private static Phone nG;private int mCallStatus;}
 static class Wrong {private static Wrong nG;private String mCallStatus;}
 @Test public void callsAndUnknownYieldToStock(){Phone.nG=new Phone();StockCallGuard g=new StockCallGuard(Phone.class);assertFalse(g.stockRequired());Phone.nG.mCallStatus=1;assertTrue(g.stockRequired());Phone.nG.mCallStatus=2;assertTrue(g.stockRequired());Phone.nG.mCallStatus=-1;assertTrue(g.stockRequired());Phone.nG=null;assertTrue(g.stockRequired());assertTrue(new StockCallGuard(Wrong.class).stockRequired());assertTrue(new StockCallGuard(null).stockRequired());}
}
