package kr.blackr.split.hook;

import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

/** Reversible, opt-in window geometry lease. Not connected to the live hook. */
public final class PanelHeightLease {
    static final int BAR_TOP = 635;
    private final WindowManager wm;
    private View root;
    private WindowManager.LayoutParams original;
    private WindowManager.LayoutParams applied;
    public PanelHeightLease(WindowManager wm) { if(wm==null) throw new IllegalArgumentException(); this.wm=wm; }
    public boolean acquire(View target,int reservedTop) {
        if(root!=null||target==null||!(target.getLayoutParams() instanceof WindowManager.LayoutParams))return false;
        WindowManager.LayoutParams p=(WindowManager.LayoutParams)target.getLayoutParams();
        // Restrict only an observed, explicitly positioned, right-side full-height panel.
        if(p.type!=2045||p.x!=1276||p.y!=0||p.width!=644||(p.height!=720 && p.height!=ViewGroup.LayoutParams.MATCH_PARENT)||reservedTop!=BAR_TOP||target.getWidth()!=644||target.getHeight()!=720)return false;
        WindowManager.LayoutParams old=new WindowManager.LayoutParams();old.copyFrom(p);
        WindowManager.LayoutParams next=new WindowManager.LayoutParams();next.copyFrom(p);next.height=reservedTop;next.gravity=(p.gravity & ~android.view.Gravity.VERTICAL_GRAVITY_MASK)|android.view.Gravity.TOP;
        try{wm.updateViewLayout(target,next);}catch(RuntimeException e){return false;}
        WindowManager.LayoutParams expected=new WindowManager.LayoutParams();expected.copyFrom(next);
        root=target;original=old;applied=expected;return true;
    }
    /** Never restore stale values over a subsequent independent stock layout update. */
    public boolean release(){
        View target=root;WindowManager.LayoutParams saved=original,ours=applied;
        if(target==null)return false;
        if(!(target.getLayoutParams() instanceof WindowManager.LayoutParams)){clear();return false;}
        WindowManager.LayoutParams now=(WindowManager.LayoutParams)target.getLayoutParams();
        if(now.type!=ours.type||now.height!=ours.height){clear();return false;}
        // Restore only the height we own, preserving newer stock changes to all other fields.
        WindowManager.LayoutParams restored=new WindowManager.LayoutParams();restored.copyFrom(now);restored.height=saved.height;
        if((now.gravity & android.view.Gravity.VERTICAL_GRAVITY_MASK)==(ours.gravity & android.view.Gravity.VERTICAL_GRAVITY_MASK))
            restored.gravity=(now.gravity & ~android.view.Gravity.VERTICAL_GRAVITY_MASK)|(saved.gravity & android.view.Gravity.VERTICAL_GRAVITY_MASK);
        try{wm.updateViewLayout(target,restored);clear();return true;}catch(RuntimeException e){return false;}
    }
    private void clear(){root=null;original=null;applied=null;}
}
