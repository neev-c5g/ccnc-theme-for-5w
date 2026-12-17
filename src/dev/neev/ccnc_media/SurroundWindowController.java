package dev.neev.ccnc_media;

import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

/** Reversible handling of the stock camera window. All calls run on its UI thread. */
final class SurroundWindowController {
    private View camera;
    private WindowManager manager;
    private WindowManager.LayoutParams original;
    private WindowManager.LayoutParams applied;
    private boolean changed;
    private boolean updating;
    boolean owns(View v) { return v!=null && v==camera; }
    boolean isPlaced() { return changed; }

    static boolean isStockCamera(WindowManager.LayoutParams p) {
        return p != null && p.type == 2035 && "AvmCamera".contentEquals(String.valueOf(p.getTitle()));
    }
    private static WindowManager.LayoutParams copy(WindowManager.LayoutParams p) {
        WindowManager.LayoutParams out = new WindowManager.LayoutParams();
        out.copyFrom(p);
        return out;
    }
    boolean attach(View v, WindowManager wm, WindowManager.LayoutParams p) {
        if (v==null || wm==null || !isStockCamera(p) || changed) return false;
        camera=v; manager=wm; original=copy(p); applied=null;
        return true;
    }
    /** Remember stock changes without mistaking our own layout for the stock one. */
    void stockUpdate(View v, WindowManager.LayoutParams p) {
        if (updating || v!=camera || !isStockCamera(p)) return;
        WindowManager.LayoutParams next=copy(p);
        if (changed && p==applied && original!=null) {
            int focusFlag=WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
            next.flags=(next.flags & ~focusFlag) | (original.flags & focusFlag);
            next.width=original.width; next.height=original.height;
            next.gravity=original.gravity; next.x=original.x; next.y=original.y;
        } else changed=false;
        original=next;
    }
    boolean place(SurroundGeometry box) {
        if (box==null || camera==null || manager==null || original==null) return false;
        if (changed && applied!=null && applied.x==box.x && applied.y==box.y
                && applied.width==box.width && applied.height==box.height) return false;
        WindowManager.LayoutParams next=copy(original);
        next.gravity=Gravity.LEFT|Gravity.TOP;
        next.flags|=WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        next.x=box.x; next.y=box.y; next.width=box.width; next.height=box.height;
        // A throwing update can still have partially changed the window: retain
        // the original and keep the restore path armed until it succeeds.
        changed=true; applied=next;
        if (update(next)) return true;
        restore();
        return false;
    }
    boolean restore() {
        if (!changed) return true;
        if (camera==null || manager==null || original==null) return false;
        if (!update(copy(original))) return false;
        changed=false; applied=null;
        return true;
    }
    void removed(View v) {
        if (v!=camera) return;
        camera=null; manager=null; original=null; applied=null; changed=false; updating=false;
    }
    private boolean update(WindowManager.LayoutParams p) {
        updating=true;
        try { manager.updateViewLayout(camera,p); return true; }
        catch (RuntimeException e) { return false; }
        finally { updating=false; }
    }
}
