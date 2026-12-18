package kr.blackr.split.media;

/**
 * Steering-wheel call key during a CarPlay call.
 *
 * Car, 2026-12-18 22:32 (DiPO build 3b26cd…): the phone never reported its call state to DiPO during the call
 * ("CallerList getDirection() uuid is null", no onReceiveCallStatus), so DiPO treated the call as idle and sent
 * HookSwitch for the call key. On an active call the iPhone takes HookSwitch as hold/resume, so the call could not
 * be ended with the key. DiPO itself sends Drop for a call it knows to be active.
 *
 * A call in progress is told apart from a ringing one by the microphone: CarPlay opens the audio input only for a
 * call that is being dialled or is connected, never while it rings. HookSwitch is therefore turned into Drop only
 * while the phone-call resource is held and the input is open; a ringing call is still answered.
 */
final class CarPlayCallKey {
    private boolean inputOpen, dropPending;
    synchronized void inputOpened(){inputOpen=true;}
    synchronized void inputClosed(){inputOpen=false;}
    synchronized void sessionEnded(){inputOpen=false;dropPending=false;}
    /** @return true when this HookSwitch edge has to be sent as Drop. The release follows its own press. */
    synchronized boolean dropInstead(String key,boolean down,boolean phoneCallHeld){
        if(!"HookSwitch".equals(key))return false;
        if(down){dropPending=inputOpen && phoneCallHeld;return dropPending;}
        boolean drop=dropPending;dropPending=false;return drop;
    }
}
