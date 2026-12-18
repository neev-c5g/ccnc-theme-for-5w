package kr.blackr.split.core;
import org.junit.Test;
import static org.junit.Assert.*;
public class PhoneStateTest {
 @Test public void mapsObservedStatesAndProtectsAgainstStaleDetails(){
  PhoneState incoming=PhoneState.fromStock(4,"the user","01000000000",1234);assertEquals(PhoneState.Kind.INCOMING,incoming.kind);assertEquals("the user",incoming.caller);assertEquals(-1,incoming.elapsedMillis);
  PhoneState active=PhoneState.fromStock(2,"","01000000000",3400);assertEquals(PhoneState.Kind.ACTIVE,active.kind);assertEquals("01000000000",active.caller);assertEquals(3400,active.elapsedMillis);
  PhoneState idle=PhoneState.fromStock(0,"이전 이름","01000000000",3400);assertEquals(PhoneState.Kind.IDLE,idle.kind);assertEquals("",idle.caller);assertEquals(-1,idle.elapsedMillis);
  PhoneState unknown=PhoneState.fromStock(6,"이전 이름","01000000000",3400);assertEquals(PhoneState.Kind.UNKNOWN,unknown.kind);assertEquals("",unknown.caller);
 }
 @Test public void rejectsInvalidElapsedTimes(){assertEquals(-1,PhoneState.fromStock(2,"a","",-2).elapsedMillis);assertEquals(-1,PhoneState.fromStock(2,"a","",Long.MAX_VALUE).elapsedMillis);}
}
