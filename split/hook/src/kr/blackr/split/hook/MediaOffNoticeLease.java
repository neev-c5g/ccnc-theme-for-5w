package kr.blackr.split.hook;

/** Owns an OEM notice only after its replacement has actually become visible.
 * All methods and callbacks must be called on the same UI thread.
 * The event detector and window implementation must independently identify the
 * original Media Off notice before creating a lease.
 */
final class MediaOffNoticeLease {
    interface Scheduler { long now(); void postDelayed(Runnable task,long delayMillis); }
    interface Surface {
        /** Attach a replacement and invoke rendered after a readable frame was drawn. */
        boolean attach(Runnable rendered);
        boolean isReadable();
        void remove();
    }
    interface Original {
        boolean isCurrent();
        /** Hide only the identified OEM content; return false if it was not hidden. */
        boolean hide();
        /** Restore any owned alpha/background even if hide failed part way through. */
        void restore();
    }
    private static final long READY_TIMEOUT_MS=750;
    private final Scheduler scheduler;
    private long nextToken;
    private long token;
    private long deadline;
    private Surface surface;
    private Original original;
    private boolean hidden;

    MediaOffNoticeLease(Scheduler scheduler){this.scheduler=scheduler;}

    /** Start one notice, or leave the OEM visible when the host cannot attach. */
    boolean start(Surface nextSurface,Original nextOriginal){
        clear();
        if(nextSurface==null || nextOriginal==null)return false;
        try{if(!nextOriginal.isCurrent())return false;}catch(RuntimeException e){return false;}
        final long id=++nextToken;
        token=id;surface=nextSurface;original=nextOriginal;deadline=scheduler.now()+READY_TIMEOUT_MS;
        try{
            if(!surface.attach(()->frame(id))){clear();return false;}
            scheduler.postDelayed(()->{if(token==id&&!hidden)clear();},READY_TIMEOUT_MS);
            return true;
        }catch(RuntimeException failure){clear();return false;}
    }

    private void frame(long id){
        if(token!=id || hidden)return;
        try{
            if(scheduler.now()>=deadline || !original.isCurrent()){clear();return;}
            // A sliver while the card slides in is not a usable replacement.
            if(!surface.isReadable())return;
            if(!original.hide()){clear();return;}
            hidden=true;
            // If a synchronous hide races window removal, do not leave the OEM hidden.
            if(!surface.isReadable() || !original.isCurrent())clear();
        }catch(RuntimeException failure){clear();}
    }

    /** Call on screen-priority, theme, rail, window or original-view changes. */
    void validate(boolean priorityAllowed){
        if(token==0)return;
        try{
            if(!priorityAllowed || !original.isCurrent() || (hidden&&!surface.isReadable())
                    || (!hidden&&scheduler.now()>=deadline))clear();
        }catch(RuntimeException failure){clear();}
    }

    /** Also call when the original closes or the feature is disabled. */
    void clear(){
        Surface oldSurface=surface;Original oldOriginal=original;
        token=0;surface=null;original=null;hidden=false;deadline=0;
        if(oldOriginal!=null)try{oldOriginal.restore();}catch(RuntimeException ignored){}
        if(oldSurface!=null)try{oldSurface.remove();}catch(RuntimeException ignored){}
    }
}
