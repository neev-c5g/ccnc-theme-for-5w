package dev.neev.ccnc_media;

/** Pure candidate policy; no IPC or notification method is connected to it yet. */
final class BluetoothNoticeDeliveryGate {
    enum Action { KEEP_STOCK, REQUEST, SUPPRESS_DUPLICATE, ACCEPT, RESTORE, SUPERSEDED }
    static final class Decision {
        final Action action; final long token;
        Decision(Action action,long token){this.action=action;this.token=token;}
    }
    private static final long ACK_WINDOW_MS=1500, DUPLICATE_WINDOW_MS=800;
    private long nextToken,pendingToken,pendingStart,pendingDeadline,pendingVersion,lastDeliveredAt=-1;
    private BluetoothConnectionEvents.Event pendingEvent,lastDelivered;

    /** Caller retains the original notification until this request resolves. */
    synchronized Decision begin(BluetoothConnectionEvents.Event event,long now,boolean hostReady,long stockVersion) {
        // A different observed state breaks the duplicate sequence even if
        // this event has to use the stock UI because no host is available.
        if(event!=null && lastDelivered!=null && !sameState(lastDelivered,event)) {
            lastDelivered=null;lastDeliveredAt=-1;
        }
        if(event==null || now<0 || !hostReady || stockVersion<0)return new Decision(Action.KEEP_STOCK,0);
        if(lastDelivered!=null && now>=lastDeliveredAt && now-lastDeliveredAt<=DUPLICATE_WINDOW_MS
                && sameState(lastDelivered,event))return new Decision(Action.SUPPRESS_DUPLICATE,0);
        // Never drop a second distinct stock post while another decision is pending.
        if(pendingToken!=0)return new Decision(Action.KEEP_STOCK,0);
        nextToken++; if(nextToken<=0)nextToken=1;
        pendingToken=nextToken;pendingStart=now;pendingDeadline=now+ACK_WINDOW_MS;
        if(pendingDeadline<now){clearPending();return new Decision(Action.KEEP_STOCK,0);}
        pendingVersion=stockVersion;pendingEvent=event;
        return new Decision(Action.REQUEST,pendingToken);
    }

    /** An ACK only counts after the replacement is actually drawn and readable. */
    synchronized Action resolve(long token,long now,boolean drawn,long stockVersion) {
        if(token==0 || token!=pendingToken)return Action.SUPERSEDED;
        BluetoothConnectionEvents.Event event=pendingEvent;
        long start=pendingStart,deadline=pendingDeadline,version=pendingVersion;
        clearPending();
        // A newer stock notification already occupies the same tag: never replace it
        // with an older captured notification, even if this display failed.
        if(stockVersion!=version)return Action.SUPERSEDED;
        if(now<start || now>deadline || !drawn)return Action.RESTORE;
        lastDelivered=event;lastDeliveredAt=now;
        return Action.ACCEPT;
    }

    synchronized void breakDuplicateSequence(){lastDelivered=null;lastDeliveredAt=-1;}

    private void clearPending(){pendingToken=0;pendingStart=0;pendingDeadline=0;pendingVersion=0;pendingEvent=null;}
    private static boolean sameState(BluetoothConnectionEvents.Event a,BluetoothConnectionEvents.Event b){
        return a.connected==b.connected && a.profile.equals(b.profile);
    }
}
