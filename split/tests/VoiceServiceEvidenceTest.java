package kr.blackr.split.hook;
import android.os.IBinder;

public final class VoiceServiceEvidenceTest {
 static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
 static final class Binder implements IBinder{boolean alive=true,ping=true;public boolean isBinderAlive(){return alive;}public boolean pingBinder(){return ping;}}
 static final class Port implements VoiceServiceEvidence.Port{
  Binder binder=new Binder();boolean fail,missingInterface,dieDuringCall;int value;
  public IBinder service(){return binder;}
  public Object asInterface(IBinder b){return missingInterface?null:this;}
  public int status(Object x)throws Exception{if(fail)throw new Exception("remote failure");if(dieDuringCall)binder.alive=false;return value;}
 }
 public static void main(String[] args){
  Port p=new Port();
  check(VoiceServiceEvidence.read(null)==VoiceServiceEvidence.State.UNKNOWN,"missing port");
  check(VoiceServiceEvidence.read(p)==VoiceServiceEvidence.State.IDLE,"successful stock idle response");
  p.value=1;check(VoiceServiceEvidence.read(p)==VoiceServiceEvidence.State.ACTIVE,"successful stock active response");
  p.value=2;check(VoiceServiceEvidence.read(p)==VoiceServiceEvidence.State.UNKNOWN,"unexpected response");
  p.value=0;p.fail=true;check(VoiceServiceEvidence.read(p)==VoiceServiceEvidence.State.UNKNOWN,"exception is never idle");
  p.fail=false;p.binder.ping=false;check(VoiceServiceEvidence.read(p)==VoiceServiceEvidence.State.UNKNOWN,"unreachable binder");
  p.binder.ping=true;p.missingInterface=true;check(VoiceServiceEvidence.read(p)==VoiceServiceEvidence.State.UNKNOWN,"missing interface");
  p.missingInterface=false;p.dieDuringCall=true;check(VoiceServiceEvidence.read(p)==VoiceServiceEvidence.State.UNKNOWN,"binder death during call");
  p.binder=null;check(VoiceServiceEvidence.read(p)==VoiceServiceEvidence.State.UNKNOWN,"missing service");
  android.os.ServiceManager.current=new Binder();android.voicerecognition.IVRManager.Stub.current=()->0;
  check(VoiceServiceEvidence.read(VoiceServiceEvidence.platform())==VoiceServiceEvidence.State.IDLE,"platform reads directly from service");
  android.voicerecognition.IVRManager.Stub.current=()->{throw new Exception("binder call failed");};
  check(VoiceServiceEvidence.read(VoiceServiceEvidence.platform())==VoiceServiceEvidence.State.UNKNOWN,"direct call errors remain unknown");
  System.out.println("Voice service evidence tests passed");
 }
}
