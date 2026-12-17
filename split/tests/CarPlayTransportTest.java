package kr.blackr.split.media;

import com.daudio.app.dipo.service.DipoService;

/** The pinned adapter must choose explicit Play/Pause and preserve priority guards. */
public final class CarPlayTransportTest {
 private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
 private static void blocked(CarPlayTransport t,DipoService s,String why)throws Exception{
  int p=s.pauses,r=s.plays;check(!t.toggle(),why);check(s.pauses==p&&s.plays==r,why+" must not send");
 }
 public static void main(String[] args)throws Exception {
  CarPlayTransport t=new CarPlayTransport(CarPlayTransportTest.class.getClassLoader());
  DipoService s=new DipoService();DipoService.instance=s;
  check(t.toggle()&&s.pauses==1&&s.plays==0,"playing becomes pause request");
  check(t.toggle()&&s.pauses==1&&s.plays==1,"paused becomes play request");
  s.mode.mode=54;blocked(t,s,"not CarPlay");s.mode.mode=115;
  s.activated=false;blocked(t,s,"no active session");s.activated=true;
  s.power=true;blocked(t,s,"power off");s.power=false;
  s.call=true;blocked(t,s,"IVR");s.call=false;
  s.siri=true;blocked(t,s,"Siri");s.siri=false;
  s.tmu=true;blocked(t,s,"telematics");s.tmu=false;
  s.owner.status=1;blocked(t,s,"call state");s.owner.status=0;
  s.owner.phone=1;blocked(t,s,"phone");s.owner.phone=0;
  s.owner.speech=1;blocked(t,s,"speech");s.owner.speech=0;
  DipoService.instance=null;check(!t.toggle(),"no service");
  System.out.println("CarPlayTransportTest PASS: explicit commands, mode and priority guards");
 }
}
