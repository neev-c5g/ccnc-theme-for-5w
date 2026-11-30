package dev.neev.ccnc_media;

import java.lang.ref.WeakReference;
import java.util.concurrent.Executor;

/* JADX INFO: loaded from: classes.dex */
public final class NavigationLifecycle<T> {
    private final Target<T> target;
    private final Executor ui;
    private WeakReference<T> resumed = new WeakReference<>(null);
    private volatile State state = new State(false, new Object());
    private Object appliedReset = this.state.reset;

    public interface Target<T> {
        void attach(T t);

        void detach(T t);
    }

    private static final class State {
        final boolean enabled;
        final Object reset;

        State(boolean z, Object obj) {
            this.enabled = z;
            this.reset = obj;
        }
    }

    public NavigationLifecycle(Executor executor, Target<T> target) {
        if (executor == null || target == null) {
            throw new IllegalArgumentException("null lifecycle dependency");
        }
        this.ui = executor;
        this.target = target;
    }

    private final android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable pending;
    private void cancelHold(){
        if(pending!=null){main.removeCallbacks(pending);pending=null;}
        WarmerBar.clear();
    }
    public void onResume(T t) {
        if (t == null) {
            return;
        }
        cancelHold();
        this.resumed = new WeakReference<>(t);
        reconcile();
    }

    public void onPause(T t) {
        if (t == null) {
            return;
        }
        cancelHold();
        if(t instanceof android.app.Activity && resumed.get()==t && state.enabled){
            android.app.Activity a=(android.app.Activity)t;
            if(WarmerBar.visible(a)){
                long deadline=android.os.SystemClock.uptimeMillis()+300;
                pending=new Runnable(){
                    public void run(){
                        if(pending!=this)return;
                        android.content.ComponentName top=WarmerBar.top(a);
                        if(!a.isFinishing() && state.enabled && WarmerBar.warmer(top) && WarmerBar.show(a)){
                            main.postDelayed(this,100);return;
                        }
                        if(!a.isFinishing() && top!=null && top.equals(a.getComponentName()) && state.enabled){
                            if(a.hasWindowFocus() && WarmerBar.isShowing()){cancelHold();reconcile();return;}
                            if(android.os.SystemClock.uptimeMillis()<deadline){main.postDelayed(this,40);return;}
                        }
                        cancelHold();detachPaused(t);
                    }
                };
                main.post(pending);return;
            }
        }
        detachPaused(t);
    }
    private void detachPaused(T t){
        if(resumed.get()==t)resumed.clear();
        target.detach(t);
    }

    public synchronized void setEnabled(boolean z) {
        State state = this.state;
        this.state = new State(z, (!state.enabled || z) ? state.reset : new Object());
        this.ui.execute(new Runnable() { // from class: dev.neev.ccnc_media.NavigationLifecycle.1
            @Override // java.lang.Runnable
            public void run() {
                NavigationLifecycle.this.reconcile();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reconcile() {
        State state = this.state;
        if (this.appliedReset != state.reset) {
            cancelHold();
            this.target.detach(null);
            this.appliedReset = state.reset;
        }
        T t = this.resumed.get();
        if (!state.enabled || t == null) {
            this.target.detach(null);
        } else {
            this.target.attach(t);
        }
    }
}
