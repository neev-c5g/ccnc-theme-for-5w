package kr.blackr.split.hook;

import java.util.ArrayList;

/** An actual reverse callback is useful only within its bounded freshness window. */
final class ReverseEvidenceLease {
    private static final long MAX_AGE_MS=1200;
    private final ArrayList<Long> retired=new ArrayList<Long>();
    private long session,sequence,sentAt;
    private boolean known,reverse;

    boolean accept(long incomingSession,long incomingSequence,long time,long now,boolean incomingKnown,boolean incomingReverse){
        if(incomingSession<=0 || incomingSequence<=0 || time<=0 || now<time || now-time>MAX_AGE_MS)return false;
        if(incomingSession!=session){
            if(retired.contains(incomingSession))return false;
            if(session!=0){if(retired.size()==16)retired.remove(0);retired.add(session);}
            session=incomingSession;sequence=0;sentAt=0;known=false;reverse=false;
        }
        if(incomingSequence<=sequence || (sentAt!=0&&time<sentAt))return false;
        sequence=incomingSequence;sentAt=time;known=incomingKnown;reverse=incomingKnown&&incomingReverse;
        return true;
    }
    boolean confirmedForward(long now){return known&&!reverse&&sentAt>0&&now>=sentAt&&now-sentAt<=MAX_AGE_MS;}
    boolean confirmedReverse(long now){return known&&reverse&&sentAt>0&&now>=sentAt&&now-sentAt<=MAX_AGE_MS;}
    void clear(){session=sequence=sentAt=0;known=false;reverse=false;retired.clear();}
}
