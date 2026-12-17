package kr.blackr.split.hook;

import java.util.ArrayList;

public final class MediaOffNoticeRunnerTest {
    static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    static final class Clock implements MediaOffNoticeRunner.Scheduler {
        long now=100;final ArrayList<Runnable> queue=new ArrayList<Runnable>();
        public long now(){return now;} public void post(Runnable r){queue.add(r);}
        public void postDelayed(Runnable r,long delay){queue.add(r);}
        void one(){queue.remove(0).run();}
    }
    static final class Host implements MediaOffNoticeRunner.Driver {
        boolean allowed=true;Boolean showing=Boolean.TRUE;int updates,clears;Object last;
        public boolean permitted(){return allowed;}
        public Boolean showing(Object o){return showing;}
        public void update(Object o){updates++;last=o;}
        public void clear(){clears++;}
    }
    public static void main(String[] args){
        Clock clock=new Clock();Host host=new Host();MediaOffNoticeRunner runner=new MediaOffNoticeRunner(clock,host);
        Object one=new Object(),two=new Object();runner.afterStockShow(one);
        check(host.updates==0,"hook thread must not manipulate the view");clock.one();
        check(host.updates==1&&host.last==one,"UI start updates exact owner");
        runner.afterStockShow(two);clock.one(); // old tick
        clock.one(); // new event, replaces old generation
        check(host.last==two,"new OSD owner replaces old");int count=host.updates;
        clock.one(); // stale old generation
        check(host.updates==count,"stale callback ignored");
        host.allowed=false;clock.one();check(host.updates==count&&host.clears>=2,"priority change clears replacement");
        host.allowed=true;host.showing=Boolean.TRUE;runner.afterStockShow(one);clock.one();
        host.showing=Boolean.FALSE;clock.now+=600;clock.one();check(host.clears>=3,"closed OSD is restored and stopped");
        host.showing=null;runner.afterStockShow(one);clock.one();check(host.clears>=4,"unknown OSD fails closed");
        host.showing=Boolean.TRUE;runner.afterStockShow(one);clock.one();clock.now+=6501;clock.one();
        check(host.clears>=5,"session timeout restores stock");
        System.out.println("MediaOffNoticeRunner tests passed");
    }
}
