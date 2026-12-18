package dev.neev.ccnc_media;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/**
 * Long press on the bottom bar's media area opens the theme settings screen.
 * BottomMediaView.onTouchEvent asks touch() first (see StylePatch); true means the event is used up here.
 * The press is given back to the bar as a cancel before the settings open, so the bar's own tap does not also run.
 */
final class MediaHold {
    private MediaHold() {}
    static final long HOLD_MS = 600;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static View owner;
    private static float downX, downY;
    private static boolean fired, passing;
    private static Runnable pending;

    static boolean touch(final View view, MotionEvent event) {
        if (passing || view == null || event == null) return false;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            cancel(); fired = false; owner = null;
            if (!media(view, event.getX())) return false;
            owner = view; downX = event.getX(); downY = event.getY();
            pending = new Runnable() { @Override public void run() {
                pending = null;
                if (owner != view) return;
                fired = true;
                long now = SystemClock.uptimeMillis();
                MotionEvent stop = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, downX, downY, 0);
                passing = true;
                try { view.onTouchEvent(stop); } catch (RuntimeException ignored) { } finally { passing = false; stop.recycle(); }
                open(view.getContext());
            } };
            MAIN.postDelayed(pending, HOLD_MS);
            return false;
        }
        if (fired) {
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) { fired = false; owner = null; }
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            if (pending != null) {
                int slop = ViewConfiguration.get(view.getContext()).getScaledTouchSlop();
                if (Math.abs(event.getX() - downX) > slop || Math.abs(event.getY() - downY) > slop) cancel();
            }
            return false;
        }
        cancel();
        return false;
    }
    private static void cancel() { if (pending != null) { MAIN.removeCallbacks(pending); pending = null; } }
    /** The media area starts where the route strip ends; without that strip the whole view counts. */
    private static boolean media(View view, float x) {
        try {
            java.lang.reflect.Field f = view.getClass().getDeclaredField("routeBar"); f.setAccessible(true);
            Object bar = f.get(view);
            return !(bar instanceof View) || x >= ((View) bar).getRight();
        } catch (Exception e) { return true; }
    }
    private static void open(Context context) {
        try {
            context.startActivity(new Intent().setClassName("kr.blackr.customsplit", "kr.blackr.split.SettingsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            Log.i("ccNCMediaHold", "theme settings opened");
        } catch (RuntimeException e) { Log.w("ccNCMediaHold", "theme settings unavailable " + e.getClass().getSimpleName()); }
    }
}
