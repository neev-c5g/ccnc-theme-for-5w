package kr.blackr.split.hook;

import java.util.ArrayList;

/** Fresh camera-window evidence, not a gear or reverse-status source. */
final class CameraVisibilityLease {
    private static final long MAX_AGE_MS=1200;
    private final ArrayList<Long> retired=new ArrayList<Long>();
    private long session,sequence,sentAt;
    private boolean known,visible;

    /** Call only after permission-gated broadcast delivery; UI-thread owned. */
    boolean accept(long senderSession,long senderSequence,long timestamp,long now,boolean isKnown,boolean isVisible){
        if(senderSession<=0 || senderSequence<=0 || timestamp<=0 || now<timestamp || now-timestamp>MAX_AGE_MS)return false;
        if(senderSession!=session){
            if(retired.contains(senderSession))return false;
            if(session!=0){if(retired.size()==16)retired.remove(0);retired.add(session);}
            session=senderSession;sequence=0;known=false;visible=false;sentAt=0;
        }
        if(senderSequence<=sequence || (sentAt!=0 && timestamp<sentAt))return false;
        sequence=senderSequence;sentAt=timestamp;known=isKnown;visible=isKnown&&isVisible;
        return true;
    }
    boolean confirmedVisible(long now){return known && visible && sentAt>0 && now>=sentAt && now-sentAt<=MAX_AGE_MS;}
    boolean confirmedHidden(long now){return known && !visible && sentAt>0 && now>=sentAt && now-sentAt<=MAX_AGE_MS;}
    void clear(){session=0;sequence=0;sentAt=0;known=false;visible=false;retired.clear();}
}
