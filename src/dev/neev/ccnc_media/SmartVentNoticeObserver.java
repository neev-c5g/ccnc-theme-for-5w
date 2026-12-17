package dev.neev.ccnc_media;

import android.app.Notification;
import android.app.NotificationManager;
import android.os.Bundle;
import android.util.Log;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Method;

/** Observes the verified OEM smart-vent notification and provides safe async delivery. */
final class SmartVentNoticeObserver {
    private static boolean installed;

    static synchronized void install(final ModContext mod, final LoadedApp app) {
        if (installed || mod == null || app == null
                || app.context==null || !SmartVentNoticePolicy.PACKAGE.equals(app.packageName)) return;
        try {
            final SmartVentNoticeDispatcher dispatcher=new SmartVentNoticeDispatcher(app.context,mod);
            Method notify = NotificationManager.class.getDeclaredMethod(
                    "notify", String.class, Integer.TYPE, Notification.class);
            Bridge.hookMethod(notify, new MethodHook() {
                @Override protected void beforeHookedMethod(Param p) {
                    try {
                        if (p.args == null || p.args.length != 3
                                || !SmartVentNoticePolicy.TAG.equals(p.args[0])
                                || !Integer.valueOf(SmartVentNoticePolicy.ID).equals(p.args[1])
                                || !(p.args[2] instanceof Notification)
                                || !(p.thisObject instanceof NotificationManager)) return;
                        Bundle extras = ((Notification) p.args[2]).extras;
                        CharSequence text = extras == null ? null
                                : extras.getCharSequence(Notification.EXTRA_TEXT);
                        boolean start = SmartVentNoticePolicy.isStart(app.packageName,
                                SmartVentNoticePolicy.TAG, SmartVentNoticePolicy.ID, text);
                        Log.i("CcncSmartVentObserver", "tag=ClimateNotification_SmartVent category="
                                + (start ? "start" : "unrecognized"));
                        // All posts for this tag/id invalidate an older pending
                        // delivery, including an unrecognised newer message.
                        if(dispatcher.defer((NotificationManager)p.thisObject,p.args[0],p.args[1],(Notification)p.args[2],text))
                            p.setResult(null);
                    } catch (RuntimeException | LinkageError ignored) {
                        // A diagnostic failure must never affect stock behavior.
                    }
                }
            });
            installed = true;
        } catch (Exception | LinkageError ignored) {
            mod.log("SmartVent diagnostic hook unavailable");
        }
    }

    private SmartVentNoticeObserver() {}
}
