package splitmedia;

import android.os.Binder;
import android.os.Handler;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Read-only hook. System UID check is an origin filter, not unique authentication. */
public final class StockBluetoothFeed {
    public interface Mode { int current(); }
    public interface Listener { void onSnapshot(MediaSnapshot snapshot); }
    private final StockMediaAdapter adapter = new StockMediaAdapter();
    private final Handler ui;
    private final Mode mode;
    private final Listener listener;
    private volatile boolean active;
    private boolean installed;
    private long generation;
    private java.lang.ref.WeakReference<Object> controlTarget=new java.lang.ref.WeakReference<Object>(null);
    private Method controlMethod; private Field controlListener;
    private final int bluetoothUid;
    public StockBluetoothFeed(android.content.Context context,Handler ui, Mode mode, Listener listener) {
        if(ui==null||mode==null||listener==null)throw new IllegalArgumentException();
        this.bluetoothUid=stockUid(context);this.ui=ui;this.mode=mode;this.listener=listener;
    }
    private static int stockUid(android.content.Context context) {
        String pkg="com.daudio.av.app.btaudio.ui";
        try {
            android.content.pm.PackageManager pm=context.getPackageManager();
            android.content.pm.PackageInfo info=pm.getPackageInfo(pkg,android.content.pm.PackageManager.GET_SIGNATURES);
            int uid=info.applicationInfo.uid;
            String[] owners=pm.getPackagesForUid(uid);
            if(uid<10000 || owners==null || owners.length!=1 || !pkg.equals(owners[0]) ||
                    info.signatures==null || info.signatures.length!=1)return -1;
            byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(info.signatures[0].toByteArray());
            StringBuilder hex=new StringBuilder();
            for(byte b:digest)hex.append(String.format(java.util.Locale.US,"%02x",b & 255));
            return "da89de98d062610e6304cd3c1ad032b9fb03ff1a0ffca96d380f13471dd458ee".contentEquals(hex)?uid:-1;
        }catch(Exception e){return -1;}
    }
    public synchronized boolean start(ClassLoader loader) {
        if(installed){active=true;generation++;return true;}
        try {
            Class<?> cls=Class.forName("com.hkmc.splitaidl.BtAudioSplitStatus",false,loader);
            Class<?> owner=Class.forName("com.mobis.splitscreen.right.k.w",false,loader);
            final Field song=cls.getDeclaredField("mSongTitle"),artist=cls.getDeclaredField("mArtistName"),play=cls.getDeclaredField("mPlayPauseStatus");
            if(song.getType()!=String.class||artist.getType()!=String.class||play.getType()!=Integer.TYPE)return false;
            song.setAccessible(true);artist.setAccessible(true);play.setAccessible(true);
            Method target=owner.getDeclaredMethod("updateBtAudioSplitStatus",cls);target.setAccessible(true);
            active=true;generation++;
            Bridge.hookMethod(target,new MethodHook(){@Override protected void beforeHookedMethod(Param p){
                try {
                    if(!active||Binder.getCallingUid()!=bluetoothUid||mode.current()!=54||p.args==null||p.args.length!=1||p.args[0]==null)return;
                    captureControl(p.thisObject);
                    Object item=p.args[0];final String t=(String)song.get(item),a=(String)artist.get(item);final int s=play.getInt(item);final long position=cls.getField("mPosition").getLong(item),duration=cls.getField("mLength").getLong(item);final long run;
                    synchronized(StockBluetoothFeed.this){run=generation;}
                    ui.post(new Runnable(){public void run(){synchronized(StockBluetoothFeed.this){
                        if(!active||generation!=run||mode.current()!=54)return;
                        MediaSnapshot value=adapter.acceptBluetooth(54,true,t,a,s,position,duration);if(value!=null)listener.onSnapshot(value);
                    }}});
                }catch(Exception ignored){}catch(LinkageError ignored){}
            }});
            installed=true;return true;
        }catch(Exception ignored){active=false;return false;}catch(LinkageError ignored){active=false;return false;}
    }
    private synchronized void captureControl(Object owner) {
        try {
            if(owner==null || !"com.mobis.splitscreen.right.k.w".equals(owner.getClass().getName()))return;
            Field field=owner.getClass().getDeclaredField("Rl");field.setAccessible(true);Object target=field.get(owner);Class<?> type=field.getType();
            if(target==null||!"com.mobis.splitscreen.right.k.q".equals(type.getName())||!type.isInstance(target))return;
            Method method=type.getDeclaredMethod("at",Integer.TYPE);Field listener=type.getDeclaredField("AW");
            if(method.getReturnType()!=Void.TYPE||!"com.hkmc.splitaidl.ISplitBtAudioListener".equals(listener.getType().getName()))return;
            method.setAccessible(true);listener.setAccessible(true);controlTarget=new java.lang.ref.WeakReference<Object>(target);controlMethod=method;controlListener=listener;
        }catch(Exception ignored){}catch(LinkageError ignored){}
    }
    public synchronized boolean canToggle(){try{Object target=controlTarget.get();return active&&mode.current()==54&&target!=null&&controlMethod!=null&&controlListener!=null&&controlListener.get(target)!=null;}catch(Exception e){return false;}}
    public synchronized boolean toggle(){try{if(!canToggle())return false;Object target=controlTarget.get();if(target==null)return false;controlMethod.invoke(target,0);return true;}catch(Exception e){return false;}catch(LinkageError e){return false;}}
    /** Invalidate queued callbacks and cached metadata on unsubscribe or mode change. */
    public synchronized void stop(){active=false;generation++;adapter.reset(-1);controlTarget.clear();controlMethod=null;controlListener=null;}
}
