package kr.blackr.split.hook;

import java.lang.ref.WeakReference;

/** Serializes an observed stock q.w() invocation onto the UI thread.
 * It does not register a hook; an owner must provide the sole hook and live
 * configuration/priority evidence. All driver calls run on the UI thread.
 */
final class MediaOffNoticeRunner {
    interface Scheduler {
        long now();
        void post(Runnable work);
        void postDelayed(Runnable work,long delay);
    }
    interface Driver {
        /** False includes missing or stale priority/configuration evidence. */
        boolean permitted();
        /** Null means the original OSD state cannot yet be established. */
        Boolean showing(Object owner);
        void update(Object owner);
        void clear();
    }
    private static final long INTERVAL_MS=80, START_GRACE_MS=500, MAX_SESSION_MS=6500;
    private final Scheduler scheduler;
    private final Driver driver;
    private int generation;
    private long started;
    private WeakReference<Object> owner;

    MediaOffNoticeRunner(Scheduler scheduler,Driver driver) {
        if(scheduler==null || driver==null)throw new IllegalArgumentException();
        this.scheduler=scheduler;this.driver=driver;
    }

    /** Safe to invoke from the hook thread; ownership and views are touched on UI. */
    void afterStockShow(final Object stockOwner) {
        if(stockOwner==null)return;
        scheduler.post(()->{
            stop();
            owner=new WeakReference<Object>(stockOwner);
            started=scheduler.now();
            tick(generation);
        });
    }
    /** Call on the UI thread when disabled or its host is destroyed. */
    void stop(){generation++;owner=null;started=0;driver.clear();}
    private void tick(final int token) {
        if(token!=generation || owner==null)return;
        Object stockOwner=owner.get();long now=scheduler.now();
        try {
            if(stockOwner==null || now<started || now-started>=MAX_SESSION_MS || !driver.permitted()) {stop();return;}
            Boolean visible=driver.showing(stockOwner);
            if(!Boolean.TRUE.equals(visible)) {
                driver.clear();
                if(visible==null || now-started>=START_GRACE_MS){stop();return;}
            } else driver.update(stockOwner);
            scheduler.postDelayed(()->tick(token),INTERVAL_MS);
        } catch(RuntimeException | LinkageError failed) {stop();}
    }
}
