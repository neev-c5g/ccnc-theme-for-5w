package kr.blackr.split.hook;

public final class CameraVisibilityLeaseTest {
    static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    public static void main(String[] args){
        CameraVisibilityLease lease=new CameraVisibilityLease();long now=10000;
        check(!lease.confirmedHidden(now),"initial state unknown");
        check(lease.accept(10,1,now,now,true,false),"hidden evidence accepted");
        check(lease.confirmedHidden(now),"hidden permitted while fresh");
        check(!lease.confirmedHidden(now+1201),"expired evidence cannot pass");
        check(!lease.accept(10,1,now,now,true,false),"duplicate sequence rejected");
        check(!lease.accept(10,2,now-1,now,true,false),"backwards time rejected");
        check(lease.accept(10,2,now+10,now+10,true,true),"visible evidence accepted");
        check(!lease.confirmedHidden(now+10),"visible camera cannot pass");
        check(lease.accept(10,3,now+20,now+20,false,false),"unknown evidence accepted");
        check(!lease.confirmedHidden(now+20),"unknown cannot pass");
        check(lease.accept(20,1,now+30,now+30,true,false),"new process session accepted");
        check(!lease.accept(10,4,now+40,now+40,true,false),"old process cannot override new session");
        check(!lease.accept(20,2,now+100,now+50,true,false),"future timestamp rejected");
        lease.clear();check(!lease.confirmedHidden(now+30),"reset unknown");
        System.out.println("CameraVisibilityLease tests passed");
    }
}
