package dev.neev.ccnc_media;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Point;
import android.os.SystemClock;
import android.os.Looper;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.List;

/** Places an active stock camera window only while the selected widget presents live frames. */
final class SurroundHooks {
    private static final SurroundWindowController window = new SurroundWindowController();
    private static final String FULLSCREEN = "dev.blackr.ccnc.shortcuts.SURROUND_FULLSCREEN";
    private static final String CONTROL = "dev.blackr.ccnc.shortcuts.permission.SURROUND_CONTROL";
    private static final String BOUNDS = "dev.blackr.ccnc.shortcuts.SURROUND_BOUNDS";
    private static final String SYSTEM_SENDER = "android.permission.STATUS_BAR_SERVICE";
    private static final SurroundBoundsLease bounds = new SurroundBoundsLease();
    private static Handler boundsHandler;
    private static long frameDeadline;
    private static final Runnable expireBounds = new Runnable() {
        @Override public void run() {
            long now=SystemClock.elapsedRealtime();
            if (now>=frameDeadline || bounds.get(now)==null) {
                if (!window.restore()) boundsHandler.postDelayed(this,100);
            }
        }
    };
    private static boolean installed;
    private static boolean fullscreenRequested;
    private static volatile Boolean physicalReverse;
    private static volatile int cameraMode=-1;
    private static SurroundStatusPublisher status;
    private static ModContext statusMod;
    private SurroundHooks() {}

    static synchronized void install(final ModContext mod, LoadedApp app) {
        if (installed || app==null || !"com.hkmc.system.app.rearcamera".equals(app.packageName)) return;
        try {
            Class<?> impl=Class.forName("android.view.WindowManagerImpl",false,app.classLoader);
            java.lang.reflect.Method add=impl.getDeclaredMethod("addView",View.class,ViewGroup.LayoutParams.class);
            java.lang.reflect.Method update=impl.getDeclaredMethod("updateViewLayout",View.class,ViewGroup.LayoutParams.class);
            java.lang.reflect.Method remove=impl.getDeclaredMethod("removeView",View.class);
            java.lang.reflect.Method removeNow=impl.getDeclaredMethod("removeViewImmediate",View.class);
            // Do not register duplicate hooks if a partial registration fails.
            installed=true;
            Bridge.hookMethod(add,new MethodHook() {
                @Override protected void afterHookedMethod(Param p) {
                    try {
                        if (!mod.enabled() || p.hasThrowable() || p.args==null || p.args.length!=2
                                || !(p.args[0] instanceof View) || !(p.args[1] instanceof WindowManager.LayoutParams)
                                || !(p.thisObject instanceof WindowManager)) return;
                        WindowManager.LayoutParams lp=(WindowManager.LayoutParams)p.args[1];
                        if (window.attach((View)p.args[0],(WindowManager)p.thisObject,lp)) mod.log("surround camera window observed");
                    } catch (RuntimeException ignored) {} catch (LinkageError ignored) {}
                }
            });
            Bridge.hookMethod(update,new MethodHook() {
                @Override protected void afterHookedMethod(Param p) {
                    try {
                        if (p.hasThrowable() || p.args==null || p.args.length!=2 || !(p.args[0] instanceof View)
                                || !(p.args[1] instanceof WindowManager.LayoutParams)) return;
                        window.stockUpdate((View)p.args[0],(WindowManager.LayoutParams)p.args[1]);
                    } catch (RuntimeException ignored) {} catch (LinkageError ignored) {}
                }
            });
            MethodHook removed=new MethodHook() {
                @Override protected void afterHookedMethod(Param p) {
                    try { if (!p.hasThrowable() && p.args!=null && p.args.length==1 && p.args[0] instanceof View) {
                        View v=(View)p.args[0]; if(window.owns(v)){fullscreenRequested=false;cameraMode=-1;publishStatus();} window.removed(v);
                    } }
                    catch (RuntimeException ignored) {} catch (LinkageError ignored) {}
                }
            };
            Bridge.hookMethod(remove,removed);
            Bridge.hookMethod(removeNow,removed);
            if (app.context!=null) {
                statusMod=mod; status=new SurroundStatusPublisher(app.context); publishStatus();
                app.context.registerReceiver(new BroadcastReceiver() {
                    @Override public void onReceive(Context context,Intent intent) {
                        if (mod.enabled() && intent!=null && FULLSCREEN.equals(intent.getAction()) && window.isPlaced()) {
                            fullscreenRequested=true;
                            publishStatus(); window.restore();
                        }
                    }
                },new IntentFilter(FULLSCREEN),CONTROL,null);
                boundsHandler=new Handler(Looper.getMainLooper());
                app.context.registerReceiver(new BroadcastReceiver() {
                    @Override public void onReceive(Context context,Intent intent) {
                        if (!mod.enabled() || intent==null || !BOUNDS.equals(intent.getAction())) return;
                        try {
                            long now=SystemClock.elapsedRealtime();
                            if (!intent.getBooleanExtra("selected",false)) {
                                bounds.clear(); window.restore();
                            } else {
                                WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
                                Point display=new Point(); wm.getDefaultDisplay().getRealSize(display);
                                SurroundGeometry box=SurroundGeometry.create(display.x,display.y,
                                        intent.getIntExtra("left",-1),intent.getIntExtra("top",-1),
                                        intent.getIntExtra("right",-1),intent.getIntExtra("bottom",-1));
                                long sent=intent.getLongExtra("time",-1);
                                long frame=intent.getLongExtra("frameTime",-1);
                                boolean ready=intent.getBooleanExtra("fresh",false) && frame>=0 && frame<=sent
                                        && frame<=now && now-frame<500 && box!=null && box.x>=display.x/2;
                                if (bounds.update(now,sent,box) && ready && canPlace()) {
                                    frameDeadline=frame+500;
                                    window.place(box);
                                } else {
                                    frameDeadline=0;
                                    window.restore();
                                }
                            }
                            boundsHandler.removeCallbacks(expireBounds);
                            long remaining=bounds.remaining(now);
                            if (window.isPlaced()) boundsHandler.postDelayed(expireBounds,
                                    Math.max(1,Math.min(remaining,frameDeadline-now)));
                        } catch (RuntimeException e) { bounds.clear(); window.restore(); }
                    }
                },new IntentFilter(BOUNDS),SYSTEM_SENDER,null);
                final Context cameraContext=app.context;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override public void run() { observeExisting(mod,cameraContext); }
                });
            }
        } catch (Exception e) { mod.log("surround window observation unavailable"); }
        catch (LinkageError e) { mod.log("surround window observation unavailable"); }
    }

    /** The stock window may have been added before this mod was loaded. */
    private static void observeExisting(ModContext mod,Context context) {
        if (!mod.enabled())return;
        try {
            Class<?> cls=Class.forName("android.view.WindowManagerGlobal");
            Object global=cls.getMethod("getInstance").invoke(null);
            Field field=cls.getDeclaredField("mViews");field.setAccessible(true);
            Object views=field.get(global);
            int count=views instanceof List?((List<?>)views).size():Array.getLength(views);
            WindowManager manager=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
            for(int i=0;i<count;i++) {
                Object item=views instanceof List?((List<?>)views).get(i):Array.get(views,i);
                if (!(item instanceof View))continue;
                View view=(View)item;ViewGroup.LayoutParams p=view.getLayoutParams();
                if (p instanceof WindowManager.LayoutParams && window.attach(view,manager,(WindowManager.LayoutParams)p)) {
                    mod.log("surround camera window observed");return;
                }
            }
        } catch (Exception ignored) {} catch (LinkageError ignored) {}
    }

    static void disable() {
        Looper main=Looper.getMainLooper();
        physicalReverse=null; cameraMode=-1;
        if (main!=null) new Handler(main).post(new Runnable() { @Override public void run() { bounds.clear();window.restore();publishStatus(); } });
    }
    static Boolean physicalReverse(){return physicalReverse;}
    static void reverseChanged(boolean reverse) {
        physicalReverse=Boolean.valueOf(reverse);
        publishStatus();
        if (!reverse)return;
        Looper looper=Looper.getMainLooper();
        if (looper==null)return;
        Runnable restore=new Runnable(){@Override public void run(){bounds.clear();window.restore();}};
        if (Looper.myLooper()==looper)restore.run();else new Handler(looper).postAtFrontOfQueue(restore);
    }
    static void cameraMode(int mode){cameraMode=mode;publishStatus();}
    private static boolean canPlace(){
        return statusMod!=null && statusMod.enabled() && !fullscreenRequested && Boolean.FALSE.equals(physicalReverse)
                && (cameraMode==3 || cameraMode==22);
    }
    private static void publishStatus(){
        Looper main=Looper.getMainLooper();if(main==null)return;
        Runnable send=new Runnable(){@Override public void run(){
            if(!canPlace() && window.isPlaced())window.restore();
            if(status!=null)status.update(statusMod!=null&&statusMod.enabled(),fullscreenRequested,physicalReverse,cameraMode);
        }};
        if(Looper.myLooper()==main)send.run();else new Handler(main).postAtFrontOfQueue(send);
    }

}
