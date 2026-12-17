package kr.blackr.split.climate;

import android.os.IBinder;
import android.os.IInterface;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/** Manager connectivity must be rejected when the actual service binder dies. */
public final class StockClimateManagerAliveTest {
    static final class FakeManager { public Object mService; }
    static void check(boolean value, String what) { if (!value) throw new AssertionError(what); }
    static IInterface service(final boolean alive) {
        IBinder binder=(IBinder)Proxy.newProxyInstance(IBinder.class.getClassLoader(),new Class<?>[]{IBinder.class},
                (p,m,a)->"isBinderAlive".equals(m.getName()) ? alive : null);
        return (IInterface)Proxy.newProxyInstance(IInterface.class.getClassLoader(),new Class<?>[]{IInterface.class},
                (p,m,a)->"asBinder".equals(m.getName()) ? binder : null);
    }
    public static void main(String[] args) throws Exception {
        StockClimateFeed feed=new StockClimateFeed(null,null,null);
        Field manager=StockClimateFeed.class.getDeclaredField("manager"); manager.setAccessible(true);
        Field serviceField=StockClimateFeed.class.getDeclaredField("serviceField"); serviceField.setAccessible(true);
        Method alive=StockClimateFeed.class.getDeclaredMethod("managerAlive"); alive.setAccessible(true);
        check(!((Boolean)alive.invoke(feed)),"no manager");
        FakeManager fake=new FakeManager(); manager.set(feed,fake);
        check((Boolean)alive.invoke(feed),"unknown framework variant stays compatible");
        serviceField.set(feed,FakeManager.class.getDeclaredField("mService"));
        check(!((Boolean)alive.invoke(feed)),"missing service");
        fake.mService=service(false);
        check(!((Boolean)alive.invoke(feed)),"dead binder");
        fake.mService=service(true);
        check((Boolean)alive.invoke(feed),"live binder");
        fake.mService=new Object();
        check(!((Boolean)alive.invoke(feed)),"unexpected service type");
        System.out.println("climate binder liveness: OK");
    }
}
