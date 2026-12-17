package kr.blackr.split.hook;
import java.util.ArrayList;
import java.util.List;

public final class MediaOffNoticeLeaseTest {
    static void check(boolean v,String message){if(!v)throw new AssertionError(message);}
    static final class Clock implements MediaOffNoticeLease.Scheduler {
        long now;final List<Runnable> timers=new ArrayList<>();
        public long now(){return now;}
        public void postDelayed(Runnable task,long delay){timers.add(task);}
        void fire(){List<Runnable> copy=new ArrayList<>(timers);timers.clear();for(Runnable r:copy)r.run();}
    }
    static final class Surface implements MediaOffNoticeLease.Surface {
        Runnable draw;boolean attached,readable,allowed=true;int removals;
        public boolean attach(Runnable r){draw=r;attached=allowed;return allowed;}
        public boolean isReadable(){return attached&&readable;}
        public void remove(){attached=false;removals++;}
        void draw(){draw.run();}
    }
    static final class Original implements MediaOffNoticeLease.Original {
        boolean current=true,hidden,hideSuccess=true,throwAfterHide;int hides,restores;
        public boolean isCurrent(){return current;}
        public boolean hide(){hides++;hidden=true;if(throwAfterHide)throw new IllegalStateException();return hideSuccess;}
        public void restore(){hidden=false;restores++;}
    }
    public static void main(String[] args){
        Clock clock=new Clock();MediaOffNoticeLease lease=new MediaOffNoticeLease(clock);
        Surface surface=new Surface();Original original=new Original();
        check(lease.start(surface,original),"attach");surface.draw();
        check(!original.hidden,"sliver cannot hide stock");surface.readable=true;surface.draw();
        check(original.hidden&&original.hides==1,"drawn readable card hides original once");surface.draw();check(original.hides==1,"duplicate frames ignored");
        surface.readable=false;lease.validate(true);check(!original.hidden&&!surface.attached,"loss of rendering restores original");
        surface=new Surface();original=new Original();check(lease.start(surface,original),"attach again");clock.now=751;clock.fire();
        check(!surface.attached&&!original.hidden,"no draw restores OEM at deadline");
        clock.now=1000;surface=new Surface();original=new Original();original.throwAfterHide=true;lease.start(surface,original);surface.readable=true;surface.draw();
        check(!original.hidden&&!surface.attached,"partial hide failure restored");
        surface=new Surface();original=new Original();surface.allowed=false;check(!lease.start(surface,original),"attach failure");check(!original.hidden,"stock remains on attach failure");
        surface=new Surface();original=new Original();lease.start(surface,original);Runnable stale=surface.draw;Surface old=surface;Original prior=original;
        surface=new Surface();original=new Original();lease.start(surface,original);surface.readable=true;stale.run();check(!original.hidden,"stale draw cannot hide replacement's original");
        surface.draw();check(original.hidden,"new frame hides new original");lease.validate(false);check(!original.hidden&&!surface.attached,"priority interruption restores");
        check(!old.attached&&!prior.hidden,"previous original was restored");clock.fire();
        surface=new Surface();original=new Original();lease.start(surface,original);surface.readable=true;original.current=false;surface.draw();
        check(!original.hidden&&!surface.attached,"changed OEM window is never hidden");
        System.out.println("MediaOffNoticeLease tests passed");
    }
}
