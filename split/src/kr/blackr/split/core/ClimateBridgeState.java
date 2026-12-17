package kr.blackr.split.core;

/** Transient state exchange between the climate service and the split panel. */
public final class ClimateBridgeState {
    private static final long MAX_AGE_MS = 2000;
    private long session, updatedAt, commandAt, commandSequence;
    private int[] snapshot;
    private int command;
    private long hostAt, panelSequence, panelRequest, panelRequestedAt;
    private boolean hostAvailable, panelWanted, panelShown, panelClosed;

    public void publish(long now, long sourceSession, int[] state) {
        if (sourceSession <= 0 || state == null || state.length != 12) {
            clear();
            return;
        }
        if (session != sourceSession) {
            command = 0;
            commandAt = 0;
            if(session!=0){panelWanted=false;panelClosed=true;panelShown=false;}
        }
        session = sourceSession;
        updatedAt = now;
        snapshot = state.clone();
    }

    public int[] snapshot(long now) {
        return fresh(now) ? snapshot.clone() : null;
    }
    public void retire(long sourceSession) { if(sourceSession>0&&session==sourceSession)clear(); }

    public long session(long now) {
        return fresh(now) ? session : 0;
    }

    /** Commands are accepted only against the session the panel displayed. */
    public long enqueue(long now, long expectedSession, int action) {
        if (!fresh(now) || expectedSession != session || command != 0 || action < 1 || action > 10) return 0;
        command = action;
        commandAt = now;
        return ++commandSequence;
    }

    /** Consume once so a lost response cannot repeat a vehicle command. */
    public int take(long now, long expectedSession) {
        if (expectedSession != session) return 0;
        int result = fresh(now) && commandAt > 0
                && now >= commandAt && now - commandAt <= MAX_AGE_MS ? command : 0;
        command = 0;
        commandAt = 0;
        return result;
    }

    public void host(long now, boolean available, long shownRequest) {
        hostAt=now;hostAvailable=available;
        if(panelRequest==0)return;
        if(shownRequest==panelRequest&&panelWanted)panelShown=true;
        else if(shownRequest==0&&panelShown){panelShown=false;panelClosed=true;panelWanted=false;}
        else if(!panelWanted&&shownRequest==0){panelClosed=true;panelShown=false;}
    }

    public long openPanel(long now) {
        if(!fresh(now)||!hostAvailable||hostAt<=0||now<hostAt||now-hostAt>MAX_AGE_MS||panelWanted||(panelRequest!=0&&!panelClosed))return 0;
        panelRequest=++panelSequence;panelRequestedAt=now;panelWanted=true;panelShown=false;panelClosed=false;
        return panelRequest;
    }

    public void closePanel(long request) {
        if(request>0&&request==panelRequest)panelWanted=false;
    }

    public long panelRequest(long now) {
        if(panelRequest==0)return 0;
        if(panelWanted&&!panelShown&&(now<panelRequestedAt||now-panelRequestedAt>5000))panelWanted=false;
        return panelRequest;
    }
    public boolean panelWanted(long now) {return panelRequest(now)>0&&panelWanted;}
    public boolean panelShown(long now,long request) {
        return request>0&&request==panelRequest&&panelShown&&hostAvailable&&hostAt>0&&now>=hostAt&&now-hostAt<=MAX_AGE_MS;
    }
    public boolean panelClosed(long request) {return request>0&&request==panelRequest&&panelClosed;}

    private boolean fresh(long now) {
        return session > 0 && snapshot != null && updatedAt > 0
                && now >= updatedAt && now - updatedAt <= MAX_AGE_MS;
    }

    private void clear() {
        session = 0;
        updatedAt = 0;
        snapshot = null;
        command = 0;
        commandAt = 0;
        panelWanted = false;
        panelClosed = true;
        panelShown = false;
    }
}
