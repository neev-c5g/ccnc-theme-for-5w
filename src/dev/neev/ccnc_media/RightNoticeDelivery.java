package dev.neev.ccnc_media;

/**
 * Pure asynchronous delivery policy for one stock tag/id per instance.
 * Caller owns scheduling, authenticated IPC, unique nonce, drawn-frame proof,
 * cancellation and actual notification replay. No Android APIs or hook installed.
 */
final class RightNoticeDelivery {
    enum Action { KEEP_STOCK, REQUEST, ACCEPT, RESTORE, SUPERSEDED }
    static final class Decision {
        final Action action;final long token,deadline;
        Decision(Action action,long token,long deadline){this.action=action;this.token=token;this.deadline=deadline;}
    }
    private static final long ACK_WINDOW_MS=1500;
    private long nextToken,pendingToken,start,deadline,version;

    /** Verification means the caller checked actual source identity and host readiness. */
    synchronized Decision begin(RightNoticeEvent event,boolean sourceVerified,boolean hostReady,long now,long stockVersion){
        if(event==null || !sourceVerified || !hostReady || now<0 || stockVersion<0 || pendingToken!=0)
            return new Decision(Action.KEEP_STOCK,0,0);
        if(now>Long.MAX_VALUE-ACK_WINDOW_MS)return new Decision(Action.KEEP_STOCK,0,0);
        if(nextToken==Long.MAX_VALUE)nextToken=0;
        pendingToken=++nextToken;start=now;deadline=now+ACK_WINDOW_MS;version=stockVersion;
        return new Decision(Action.REQUEST,pendingToken,deadline);
    }

    /** drawn is true only for a matching authenticated ACK after a readable frame. */
    synchronized Action resolve(long token,long now,boolean drawn,long stockVersion){
        if(token<=0 || token!=pendingToken)return Action.SUPERSEDED;
        long oldStart=start,oldDeadline=deadline,oldVersion=version;
        pendingToken=0;start=0;deadline=0;version=0;
        // Never replay an old notification on top of a newer one with this tag/id.
        if(stockVersion!=oldVersion)return Action.SUPERSEDED;
        return drawn && now>=oldStart && now<oldDeadline ? Action.ACCEPT : Action.RESTORE;
    }
}
