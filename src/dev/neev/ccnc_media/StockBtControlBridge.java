package dev.neev.ccnc_media;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import android.content.Context;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;

/* JADX INFO: loaded from: classes.dex */
public final class StockBtControlBridge {
    private static final String SOCKET = "ccnc_media_bt_control_v1";
    private static final StockBtControlBridge STOCK = new StockBtControlBridge();
    private static boolean installed;

    /** Runs only in the stock split-screen process; accept requests only from navigation. */
    public static synchronized void install(final ModContext mod, final LoadedApp app) {
        if (installed) return;
        try {
            Class<?> owner = Class.forName("com.mobis.splitscreen.right.k.w", false, app.classLoader);
            Class<?> status = Class.forName("com.hkmc.splitaidl.BtAudioSplitStatus", false, app.classLoader);
            Method update = owner.getDeclaredMethod("updateBtAudioSplitStatus", status);
            update.setAccessible(true);
            Bridge.hookMethod(update, new MethodHook() {
                protected void afterHookedMethod(Param p) { if (mod.enabled()) STOCK.capture(p.thisObject); }
            });
            Class<?> listener = Class.forName("com.hkmc.splitaidl.ISplitBtAudioListener", false, app.classLoader);
            Method register = owner.getDeclaredMethod("registerBtAudioSplitListener", listener);
            register.setAccessible(true);
            Bridge.hookMethod(register, new MethodHook() {
                protected void afterHookedMethod(Param p) { if (mod.enabled()) STOCK.capture(p.thisObject); }
            });
            final int naviUid = app.context.getPackageManager().getApplicationInfo("com.mnsoft.navi", 0).uid;
            final LocalServerSocket server = new LocalServerSocket(SOCKET);
            Thread thread = new Thread(new Runnable() { public void run() {
                while (true) {
                    LocalSocket socket = null;
                    try {
                        socket = server.accept();
                        socket.setSoTimeout(1000);
                        boolean ok = socket.getPeerCredentials().getUid() == naviUid
                                && mod.enabled() && AndroidRealMode.read(app.classLoader) == 54
                                && socket.getInputStream().read() == 1 && STOCK.callStock();
                        socket.getOutputStream().write(ok ? 1 : 0);
                    } catch (Exception ignored) {
                    } finally { if (socket != null) try { socket.close(); } catch (Exception ignored) {} }
                }
            } }, "ccnc-bt-control");
            thread.setDaemon(true);
            thread.start();
            installed = true;
        } catch (Exception e) { mod.log("Bluetooth control bridge unavailable"); }
          catch (LinkageError e) { mod.log("Bluetooth control bridge unavailable"); }
    }

    private synchronized boolean callStock() {
        try {
            Object target = owner.get();
            if (target == null || method == null || listenerField == null || listenerField.get(target) == null) return false;
            method.invoke(target, 0);
            return true;
        } catch (Exception ignored) { return false; }
    }

    public static void requestToggle(final Context context) {
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() { public void run() {
            if (AndroidRealMode.read(app.getClassLoader()) != 54) {
                new StockBtControlBridge().togglePlayback();
                return;
            }
            LocalSocket socket = new LocalSocket();
            try {
                socket.connect(new LocalSocketAddress(SOCKET, LocalSocketAddress.Namespace.ABSTRACT));
                socket.setSoTimeout(1000);
                socket.getOutputStream().write(1);
                if (socket.getInputStream().read() != 1) android.util.Log.w("ccNCBtControl", "stock command unavailable");
            } catch (Exception e) { android.util.Log.w("ccNCBtControl", "stock bridge unavailable"); }
            finally { try { socket.close(); } catch (Exception ignored) {} }
        } }, "ccnc-bt-request").start();
    }
    private Field listenerField;
    private Method method;
    private WeakReference<Object> owner = new WeakReference<>(null);

    public enum Command {
        PLAY_PAUSE(0),
        PREVIOUS(1),
        NEXT(2);

        final int code;

        Command(int i) {
            this.code = i;
        }
    }

    public synchronized boolean capture(Object obj) {
        if (obj != null) {
            if ("com.mobis.splitscreen.right.k.w".equals(obj.getClass().getName())) {
                try {
                    Field declaredField = obj.getClass().getDeclaredField("Rl");
                    declaredField.setAccessible(true);
                    Object obj2 = declaredField.get(obj);
                    Class<?> type = declaredField.getType();
                    if (obj2 != null && "com.mobis.splitscreen.right.k.q".equals(type.getName()) && type.isInstance(obj2)) {
                        Method declaredMethod = type.getDeclaredMethod("at", Integer.TYPE);
                        if (declaredMethod.getReturnType() != Void.TYPE) {
                            return false;
                        }
                        Field declaredField2 = type.getDeclaredField("AW");
                        if (!"com.hkmc.splitaidl.ISplitBtAudioListener".equals(declaredField2.getType().getName())) {
                            return false;
                        }
                        declaredMethod.setAccessible(true);
                        declaredField2.setAccessible(true);
                        this.owner = new WeakReference<>(obj2);
                        this.method = declaredMethod;
                        this.listenerField = declaredField2;
                        return true;
                    }
                    return false;
                } catch (LinkageError unused) {
                    return false;
                } catch (ReflectiveOperationException unused2) {
                    return false;
                } catch (SecurityException unused3) {
                    return false;
                }
            }
        }
        return false;
    }

    public synchronized boolean invoke(Command command) {
        if (command == null) return false;
        int code = command == Command.PREVIOUS ? 166 : command == Command.NEXT ? 167 : android.view.KeyEvent.keyCodeFromString("KEYCODE_SHORTCUT_MEDIA");
        return inject(code);
    }

    public synchronized boolean togglePlayback() {
        return inject(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
    }

    private boolean inject(int code) {
        if (code == android.view.KeyEvent.KEYCODE_UNKNOWN) return false;
        try {
            Class<?> cls = Class.forName("android.hardware.input.InputManager");
            Object manager = cls.getMethod("getInstance").invoke(null);
            Method inject = cls.getMethod("injectInputEvent", android.view.InputEvent.class, int.class);
            long time = android.os.SystemClock.uptimeMillis();
            android.view.KeyEvent down = new android.view.KeyEvent(time, time, android.view.KeyEvent.ACTION_DOWN, code, 0);
            android.view.KeyEvent up = new android.view.KeyEvent(time, android.os.SystemClock.uptimeMillis(), android.view.KeyEvent.ACTION_UP, code, 0);
            boolean accepted = Boolean.TRUE.equals(inject.invoke(manager, down, 0));
            boolean released = Boolean.TRUE.equals(inject.invoke(manager, up, 0));
            return accepted && released;
        } catch (Exception e) { return false; } catch (LinkageError e) { return false; }
    }

    public synchronized void clear() {
        this.owner.clear();
        this.method = null;
        this.listenerField = null;
    }
}
