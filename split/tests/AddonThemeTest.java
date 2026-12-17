package kr.blackr.split.addons;
import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.widget.FrameLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;
import kr.blackr.split.sdk.WidgetProtocol;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=19,manifest=Config.NONE)
public class AddonThemeTest {
 @Test public void subscriptionCarriesThemeAndMaintainsV1Token(){
  Context base=RuntimeEnvironment.getApplication(); final Message[] observed={null};
  final Messenger provider=new Messenger(new Handler(){@Override public void handleMessage(Message m){if(m.what==WidgetProtocol.SUBSCRIBE)observed[0]=Message.obtain(m);}});
  Context ctx=new ContextWrapper(base){@Override public boolean bindService(Intent i,ServiceConnection c,int flags){c.onServiceConnected(i.getComponent(),provider.getBinder());return true;} @Override public void unbindService(ServiceConnection c){}};
  AddonDiscovery.Addon addon=new AddonDiscovery.Addon(new ComponentName("test.package","test.package.Service"),"demo","Demo");
  AddonSession session=new AddonSession(ctx,addon,new FrameLayout(ctx),new AddonSession.Listener(){public void onStatus(String s){}});
  session.setTheme(WidgetProtocol.THEME_LIGHT);assertTrue(session.start());ShadowLooper.idleMainLooper();
  assertNotNull(observed[0]);assertEquals(1,observed[0].getData().getInt(WidgetProtocol.KEY_VERSION));assertNotNull(observed[0].getData().getString(WidgetProtocol.KEY_INSTANCE));assertEquals("light",observed[0].getData().getString(WidgetProtocol.KEY_THEME));session.close();
 }
}
