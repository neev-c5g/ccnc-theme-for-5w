package kr.blackr.split.core;
import org.junit.Test;
import static org.junit.Assert.*;
public class IncomingCallPolicyTest {
 @Test public void previouslyOpenPanelReturnsToItsPage(){IncomingCallPolicy p=new IncomingCallPolicy();assertEquals(IncomingCallPolicy.Action.SHOW_PHONE,p.update(PhoneState.Kind.INCOMING,true,true));assertEquals(IncomingCallPolicy.Action.NONE,p.update(PhoneState.Kind.ACTIVE,true,true));assertEquals(IncomingCallPolicy.Action.RESTORE_PAGE,p.update(PhoneState.Kind.IDLE,true,true));}
 @Test public void panelOpenedForCallClosesAfterwards(){IncomingCallPolicy p=new IncomingCallPolicy();assertEquals(IncomingCallPolicy.Action.OPEN_AND_SHOW,p.update(PhoneState.Kind.INCOMING,false,true));assertEquals(IncomingCallPolicy.Action.CLOSE_PANEL,p.update(PhoneState.Kind.IDLE,true,true));}
 @Test public void uncertainStateDoesNotEndOrStartCall(){IncomingCallPolicy p=new IncomingCallPolicy();assertEquals(IncomingCallPolicy.Action.NONE,p.update(PhoneState.Kind.UNKNOWN,false,true));assertEquals(IncomingCallPolicy.Action.OPEN_AND_SHOW,p.update(PhoneState.Kind.INCOMING,false,true));assertEquals(IncomingCallPolicy.Action.NONE,p.update(PhoneState.Kind.UNKNOWN,true,true));assertEquals(IncomingCallPolicy.Action.RESTORE_STOCK,p.update(PhoneState.Kind.ACTIVE,true,false));}
}
