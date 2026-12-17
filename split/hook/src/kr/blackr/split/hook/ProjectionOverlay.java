package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

/**
 * Own right-hand panel for full-screen CarPlay, where the stock split handle is
 * hidden. Owns at most three windows: an edge grip, the 644x720 panel (same
 * geometry and window type as the stock panel, but full height because CarPlay
 * has no ccNC bottom bar) and an optional climate rail over the panel's right
 * 76 px. Every entry point runs on the UI thread and never throws.
 */
final class ProjectionOverlay {
    static final int PANEL_TYPE=2045, GRIP_TYPE=2026;
    static final int PANEL_X=1276, PANEL_WIDTH=644, HEIGHT=720, GRIP_WIDTH=28, GRIP_HEIGHT=192;
    interface Port {
        /** A grip view that calls open on tap or a leftward swipe. */
        View makeGrip(Runnable open);
        /** Climate rail view or null when the rail is off. */
        View makeRail();
        void onOpened(FrameLayout panel);
        void onClosed();
    }
    private final Context context;
    private final WindowManager manager;
    private final Port port;
    private View grip,rail,closeGrip;
    /** Strip left of the open panel that folds it again (see open()). */
    // Same place as the stock handle of the open panel on the map (car capture 1.3.1: window 1224..1304,
    // line x 1291..1297, y 276..443).
    static final int CLOSE_GRIP_WIDTH=80, CLOSE_GRIP_X=1224, CLOSE_LINE_HEIGHT=168;
    private FrameLayout panel;
    private boolean railWanted;

    ProjectionOverlay(Context context,Port port){
        Object service=context==null?null:context.getSystemService(Context.WINDOW_SERVICE);
        this.context=context;this.manager=service instanceof WindowManager?(WindowManager)service:null;this.port=port;
    }
    boolean isOpen(){return panel!=null;}
    FrameLayout frame(){return panel;}
    boolean owns(View parent){return parent!=null && parent==panel;}

    /** allowed: CarPlay in front, feature on, no call/camera priority, stock panel closed. */
    void update(boolean allowed,boolean railEnabled){
        if(!allowed || manager==null || port==null){close();removeGrip();return;}
        if(panel!=null){
            if(railEnabled!=railWanted){
                railWanted=railEnabled;removeRail();
                try{panel.setPadding(0,0,railEnabled?76:0,0);}catch(RuntimeException ignored){}
                if(railEnabled)addRail();
            }
            removeGrip();return;
        }
        railWanted=railEnabled;
        if(grip==null){
            try{
                View next=port.makeGrip(()->open());
                WindowManager.LayoutParams p=params(GRIP_WIDTH,GRIP_HEIGHT,GRIP_TYPE,1920-GRIP_WIDTH,(HEIGHT-GRIP_HEIGHT)/2,"CustomSplitProjectionGrip");
                manager.addView(next,p);grip=next;
            }catch(RuntimeException | LinkageError failure){grip=null;}
        }
    }
    void open(){
        if(panel!=null || manager==null || port==null)return;
        removeGrip();
        FrameLayout next=new FrameLayout(context);
        // The climate rail window covers the panel's right 76 px, as in the stock layout.
        if(railWanted)next.setPadding(0,0,76,0);
        try{
            manager.addView(next,params(PANEL_WIDTH,HEIGHT,PANEL_TYPE,PANEL_X,0,"CustomSplitProjectionPanel"));
            panel=next;
        }catch(RuntimeException | LinkageError failure){panel=null;return;}
        if(railWanted)addRail();
        // 2026-12-17 (car, CarPlay): once open there was nothing to fold the panel with: the edge grip is removed
        // and a swipe on the panel belongs to its pages, so every touch beside it went to CarPlay. A see-through
        // strip with the handle sits just left of the panel; a tap or a swipe on it folds the panel.
        try{
            // 1.3.0 on the car: the 48x192 strip with a handle that faded after 2 s was not found; the panel could not
            // be folded. The strip is the whole height now and its handle line stays visible.
            final View handle=port.makeGrip(()->close());
            try{if(handle instanceof android.view.ViewGroup && ((android.view.ViewGroup)handle).getChildCount()>0){
                View line=((android.view.ViewGroup)handle).getChildAt(0);android.view.ViewGroup.LayoutParams lp=line.getLayoutParams();
                if(lp!=null){lp.height=CLOSE_LINE_HEIGHT;line.setLayoutParams(lp);}}}catch(RuntimeException ignored){}
            manager.addView(handle,params(CLOSE_GRIP_WIDTH,HEIGHT,GRIP_TYPE,CLOSE_GRIP_X,0,"CustomSplitProjectionCloseGrip"));
            closeGrip=handle;
            android.util.Log.i("CustomSplit","projection close strip added");
            final Runnable keep=new Runnable(){public void run(){
                if(closeGrip!=handle)return;
                try{if(handle instanceof android.view.ViewGroup && ((android.view.ViewGroup)handle).getChildCount()>0){
                    View line=((android.view.ViewGroup)handle).getChildAt(0);line.animate().cancel();line.setAlpha(1f);}}catch(RuntimeException ignored){}
                handle.postDelayed(this,1500);
            }};
            handle.postDelayed(keep,300);
        }catch(RuntimeException | LinkageError failure){closeGrip=null;android.util.Log.w("CustomSplit","projection close strip failed: "+failure);}
        // The panel has its size only after the first layout; attach afterwards.
        next.post(()->{if(panel==next){try{port.onOpened(next);}catch(RuntimeException | LinkageError failure){close();}}});
    }
    void close(){
        FrameLayout old=panel;
        removeRail();
        View handle=closeGrip;closeGrip=null;remove(handle);
        if(old==null)return;
        panel=null;
        try{port.onClosed();}catch(RuntimeException | LinkageError ignored){}
        remove(old);
    }
    void destroy(){close();removeGrip();}

    private void addRail(){
        if(rail!=null || panel==null)return;
        try{
            View next=port.makeRail();
            if(next==null)return;
            manager.addView(next,params(76,HEIGHT,GRIP_TYPE,1920-76,0,"CustomSplitProjectionRail"));rail=next;
        }catch(RuntimeException | LinkageError failure){rail=null;}
    }
    private void removeRail(){View old=rail;rail=null;remove(old);}
    private void removeGrip(){View old=grip;grip=null;remove(old);}
    private void remove(View view){
        if(view==null || manager==null)return;
        try{manager.removeViewImmediate(view);}catch(RuntimeException | LinkageError ignored){}
    }
    private static WindowManager.LayoutParams params(int width,int height,int type,int x,int y,String title){
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(width,height,type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.LEFT;p.x=x;p.y=y;p.setTitle(title);
        return p;
    }
}
