package kr.blackr.split.hook;

import android.view.View;
import android.view.ViewTreeObserver;

/** Observes a stock window's drawing pass, retrying once when an overlay is attached. */
final class OpeningDrawObserver implements ViewTreeObserver.OnPreDrawListener {
    interface Listener { boolean beforeDraw(); }
    private final Listener beforeDraw;
    private View root;
    private ViewTreeObserver observer;

    OpeningDrawObserver(Listener beforeDraw) { this.beforeDraw = beforeDraw; }

    void bind(View next) {
        ViewTreeObserver tree = next == null ? null : next.getViewTreeObserver();
        if (root == next && observer == tree && tree != null && tree.isAlive()) return;
        clear();
        if (next == null || tree == null || !tree.isAlive()) return;
        root = next;
        observer = tree;
        tree.addOnPreDrawListener(this);
    }

    void clear() {
        if (observer != null && observer.isAlive()) observer.removeOnPreDrawListener(this);
        root = null;
        observer = null;
    }

    @Override public boolean onPreDraw() {
        // A failure must never block the stock window or its safety screens.
        try { return beforeDraw.beforeDraw(); }
        catch (RuntimeException ignored) { }
        catch (LinkageError ignored) { }
        return true;
    }
}
