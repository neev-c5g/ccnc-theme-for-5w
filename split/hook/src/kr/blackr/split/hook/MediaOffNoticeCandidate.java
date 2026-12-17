package kr.blackr.split.hook;

import android.os.Handler;
import android.os.SystemClock;
import android.view.View;

/**
 * Detached integration candidate. No entry point constructs or enables this class.
 * All calls must be on the same UI thread. The caller must re-observe OEM ownership,
 * configuration and higher-priority windows for every scan; uncertainty is false.
 */
final class MediaOffNoticeCandidate {
    private final Handler ui;
    private final MediaOffNoticeLease lease;
    private MediaOffStockOriginal observed;
    private int railWidth,panelHeight,color;
    private boolean rounded,light;

    MediaOffNoticeCandidate(Handler ui) {
        if(ui==null)throw new IllegalArgumentException("UI handler required");
        this.ui=ui;
        lease=new MediaOffNoticeLease(new MediaOffNoticeLease.Scheduler(){
            public long now(){return SystemClock.elapsedRealtime();}
            public void postDelayed(Runnable task,long delay){ui.postDelayed(task,delay);}
        });
    }

    /**
     * Explicit enable and current priority/configuration evidence are mandatory.
     * A failed attempt is not retried until that particular OEM view has ended.
     */
    void update(boolean explicitlyEnabled,boolean priorityAndConfigVerified,Object off,View window,
            int requestedRailWidth,int requestedPanelHeight,boolean requestedRounded,boolean requestedLight,int requestedColor) {
        if(!explicitlyEnabled || !priorityAndConfigVerified) { clear();return; }
        MediaOffStockOriginal next=MediaOffStockOriginal.identify(off,window);
        if(next==null) { clear();return; }
        if(observed!=null && observed.same(next)) {
            if(railWidth!=requestedRailWidth || panelHeight!=requestedPanelHeight || rounded!=requestedRounded
                    || light!=requestedLight || color!=requestedColor) {
                // Do not repeatedly attach while the same OEM OSD is still alive.
                lease.clear();return;
            }
            lease.validate(true);return;
        }
        lease.clear();observed=next;
        railWidth=requestedRailWidth;panelHeight=requestedPanelHeight;rounded=requestedRounded;
        light=requestedLight;color=requestedColor;
        MediaOffNoticeSurface surface=new MediaOffNoticeSurface(next.host(),ui,railWidth,panelHeight,rounded,light,color);
        lease.start(surface,next);
    }

    void clear(){lease.clear();observed=null;}
}
