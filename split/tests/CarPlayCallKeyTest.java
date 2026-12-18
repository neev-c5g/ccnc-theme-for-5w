package kr.blackr.split.media;
public final class CarPlayCallKeyTest {
    private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    public static void main(String[] a){
        CarPlayCallKey k=new CarPlayCallKey();
        // Ringing: phone-call resource held, microphone closed -> the key still answers.
        check(!k.dropInstead("HookSwitch",true,true),"ringing press answers");
        check(!k.dropInstead("HookSwitch",false,true),"ringing release answers");
        // Connected call: microphone open -> the key ends the call, press and release alike.
        k.inputOpened();
        check(k.dropInstead("HookSwitch",true,true),"active press drops");
        check(k.dropInstead("HookSwitch",false,true),"active release drops");
        check(!k.dropInstead("HookSwitch",false,true),"stray release is not converted");
        // Siri: microphone open but no call.
        check(!k.dropInstead("HookSwitch",true,false),"siri press untouched");
        check(!k.dropInstead("HookSwitch",false,false),"siri release untouched");
        // Other keys are never touched.
        check(!k.dropInstead("Drop",true,true),"drop untouched");
        check(!k.dropInstead("Mute",true,true),"mute untouched");
        // The release follows its press even if the call ended in between.
        check(k.dropInstead("HookSwitch",true,true),"press drops");
        k.inputClosed();
        check(k.dropInstead("HookSwitch",false,false),"release follows press");
        // After the microphone closes (call held or over) the key is stock again.
        check(!k.dropInstead("HookSwitch",true,true),"closed input is stock");
        k.dropInstead("HookSwitch",false,true);
        k.inputOpened();k.sessionEnded();
        check(!k.dropInstead("HookSwitch",true,true),"session end resets");
        System.out.println("CarPlayCallKeyTest PASS");
    }
}
