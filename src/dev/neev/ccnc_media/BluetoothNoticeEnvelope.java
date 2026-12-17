package dev.neev.ccnc_media;

import java.security.SecureRandom;
import java.util.Arrays;

/** Wire-safe value only. A caller must still authenticate the receiver and origin. */
final class BluetoothNoticeEnvelope {
    private static final int NONCE_BYTES=16;
    private static final long MAX_WINDOW_MS=1500;
    final BluetoothConnectionEvents.Event event;
    final long starts,expires;
    private final byte[] nonce;
    private boolean cleared;

    private BluetoothNoticeEnvelope(BluetoothConnectionEvents.Event event,long starts,long expires,byte[] nonce){
        this.event=event;this.starts=starts;this.expires=expires;this.nonce=nonce.clone();
    }
    static BluetoothNoticeEnvelope create(BluetoothConnectionEvents.Event event,long now,long expires,SecureRandom random){
        if(event==null || random==null || now<0 || expires<now || expires-now>MAX_WINDOW_MS)return null;
        byte[] secret=new byte[NONCE_BYTES];random.nextBytes(secret);
        return new BluetoothNoticeEnvelope(event,now,expires,secret);
    }
    /** Export only through a private authenticated channel; never include device identifiers. */
    synchronized byte[] nonceForDelivery(){return cleared?null:nonce.clone();}
    synchronized boolean consumeReply(byte[] received,long now){
        if(cleared || now<starts || now>expires || received==null || received.length!=NONCE_BYTES
                || !constantTimeEquals(nonce,received))return false;
        clear();
        return true;
    }
    private static boolean constantTimeEquals(byte[] left,byte[] right){
        int diff=left.length^right.length;
        for(int i=0;i<left.length;i++)diff|=left[i]^right[i];
        return diff==0;
    }
    synchronized void clear(){cleared=true;Arrays.fill(nonce,(byte)0);}
}
