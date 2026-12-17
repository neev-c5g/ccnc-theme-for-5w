package dev.neev.ccnc_media;

import android.app.Activity;
import android.opengl.EGL14;
import android.opengl.GLES20;
import android.os.SystemClock;
import android.view.MotionEvent;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import java.nio.ByteBuffer;

/** Only the navigation renderer's own action-label band is sampled, before composition. */
final class MapPointActions {
    private static final int FIRST_Y = 653, HEIGHT = 43;
    private static volatile NavScrollMonitor owner;
    private static volatile Row row;
    private static boolean routeScreen;
    private static final MapButtonPending pending=new MapButtonPending(1200);
    interface Listener { void onPointStateChanged(); }
    private static java.lang.ref.WeakReference<Listener> listener=new java.lang.ref.WeakReference<Listener>(null);
    private static boolean installed;
    private static final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    private static final Runnable pendingExpire = new Runnable(){public void run(){
        synchronized(MapPointActions.class){
            if(owner==null || row!=null || routeScreen || pending.active(SystemClock.uptimeMillis()))return;
            pending.clear();owner.recognized(false);notifyListener();
        }
    }};
    private static final Runnable expire = new Runnable() {
        public void run(){
            synchronized(MapPointActions.class){
                Row r=row;
                if(r==null || owner==null)return;
                long remaining=1200-(SystemClock.uptimeMillis()-r.time);
                if(remaining>0){ui.postDelayed(this,remaining);return;}
                row=null;owner.recognized(false);notifyListener();
            }
        }
    };
    private static long sampled;
    private static final int[] viewport = new int[4];
    private static ByteBuffer pixels;
    static final class Row {
        final int width, count;
        final long time;
        boolean route;
        final int[] xs, ys;
        final boolean[] enabled;
        Row(int width,int count,long time) {
            this.width=width; this.count=count; this.time=time;
            xs=new int[count]; ys=new int[count]; enabled=new boolean[count];
        }
        int label(int slot){if(route)return 4+slot;return count==3 && slot>0 ? slot+1 : slot;}
        boolean enabledForLabel(int label){
            for(int slot=0;slot<count;slot++)if(label(slot)==label)return enabled[slot];
            return false;
        }
    }

    static synchronized void observe(NavScrollMonitor monitor, boolean enabled) {
        observe(monitor,enabled,false);
    }
    static synchronized void observe(NavScrollMonitor monitor, boolean enabled, boolean route){
        if(enabled){
            if(owner!=monitor || routeScreen!=route){
                row=null;pending.clear();ui.removeCallbacks(pendingExpire);
                if(!route){pending.start(SystemClock.uptimeMillis());ui.postDelayed(pendingExpire,1200);}
                notifyListener();
            }
            routeScreen=route; owner=monitor;
        } else if(owner==monitor){
            owner=null;row=null;pending.clear();ui.removeCallbacks(pendingExpire);notifyListener();
        }
    }
    static synchronized boolean isPointPreparing(){return owner!=null&&!routeScreen&&row==null&&pending.active(SystemClock.uptimeMillis());}
    static synchronized void setListener(Listener value){listener=new java.lang.ref.WeakReference<Listener>(value);}
    static synchronized void clearListener(Listener value){if(listener.get()==value)listener.clear();}
    private static void notifyListener(){
        final Listener target=listener.get();
        if(target!=null)ui.post(()->{synchronized(MapPointActions.class){if(listener.get()!=target)return;}target.onPointStateChanged();});
    }
    static synchronized void install(ClassLoader loader) {
        if(installed)return;
        try {
            java.lang.reflect.Method draw=Class.forName("com.mnsoft.navi.u",false,loader).getDeclaredMethod("bc");
            Bridge.hookMethod(draw,new MethodHook(){
                @Override protected void afterHookedMethod(Param p){if(owner!=null)sample();}
            });
            installed=true;
        }catch(Exception | LinkageError e){android.util.Log.w("CcncMapActions","Renderer unavailable",e);}
    }
    private static synchronized void sample(){
        NavScrollMonitor monitor=owner;
        long now=SystemClock.uptimeMillis();
        if(monitor==null || now-sampled<180 || EGL14.EGL_NO_CONTEXT.equals(EGL14.eglGetCurrentContext()))return;
        sampled=now;
        GLES20.glGetIntegerv(GLES20.GL_VIEWPORT,viewport,0);
        int width=viewport[2];
        if(viewport[0]!=0 || viewport[1]!=0 || viewport[3]!=720 || (width!=1920 && width!=1280))return;
        if(pixels==null)pixels=ByteBuffer.allocateDirect(1920*HEIGHT*4);
        pixels.clear();
        GLES20.glReadPixels(0,720-FIRST_Y-HEIGHT,width,HEIGHT,GLES20.GL_RGBA,GLES20.GL_UNSIGNED_BYTE,pixels);
        Row found=routeScreen ? findRoute(width,width,now) : find(width,width,now);
        if(routeScreen && found==null && width==1920)found=findRoute(width,1280,now);
        if(!routeScreen && found==null && width==1920)found=find(width,1280,now);
        boolean changed=(row==null)!=(found==null) || (found!=null && row!=null && (row.count!=found.count || row.route!=found.route));
        boolean stateChanged=changed || (found!=null&&row!=null&&!java.util.Arrays.equals(found.enabled,row.enabled));
        row=found;
        if(found!=null){pending.clear();ui.removeCallbacks(pendingExpire);}
        if(changed){
            ui.removeCallbacks(expire);
            if(found!=null)ui.postDelayed(expire,1200);
            if(found!=null || !isPointPreparing())monitor.recognized(found!=null);
        }
        if(stateChanged)notifyListener();
    }
    // Only replace a row whose labels AND stock foreground match the captured appearance.
    // Other palettes and disabled/ambiguous rows stay native, including their hit testing.
    private static Row findRoute(int stride,int width,long now){
        Row result=new Row(width,3,now);
        result.route=true;
        for(int slot=0;slot<3;slot++){
            int centre=(2*slot+1)*width/6, matches=0;
            byte[] pairs=MapLabelSamples.ROUTE[slot];
            for(int i=0;i<pairs.length;i+=4){
                int x=centre+pairs[i],y=674+pairs[i+1];
                int ink=value(stride,x,y), bg=value(stride,x+pairs[i+2],y+pairs[i+3]);
                if(Math.abs(ink-57)<=6 && bg-ink>=135)matches++;
            }
            if(matches<42)return null;
            result.xs[slot]=centre;
            result.ys[slot]=674;
            result.enabled[slot]=true;
        }
        return result;
    }
    private static Row find(int stride,int width,long now){
        for(int count=4;count>=3;count--){
            Row candidate=new Row(width,count,now);
            boolean valid=true;
            for(int slot=0;slot<count;slot++){
                int centre=(2*slot+1)*width/(2*count);
                byte[] pairs=MapLabelSamples.PAIRS[candidate.label(slot)];
                int best=0;
                for(int dy=-4;dy<=4;dy++)for(int dx=-5;dx<=5;dx++){
                    int score=0;
                    for(int i=0;i<pairs.length;i+=4){
                        int x=centre+dx+pairs[i], y=674+dy+pairs[i+1];
                        int delta=value(stride,x,y)-value(stride,x+pairs[i+2],y+pairs[i+3]);
                        if(delta>=7)score++;else if(delta<=-7)score--;
                    }
                    if(Math.abs(score)>best){best=Math.abs(score);candidate.xs[slot]=centre+dx;candidate.ys[slot]=674+dy;}
                }
                if(best<39){valid=false;break;}
            }
            if(valid){
                // Unknown/intermediate appearances are never guessed: returning
                // null releases the custom bar so the stock controls remain usable.
                for(int slot=0;slot<count;slot++){
                    int ink=0,bg=0,pos=0,neg=0,n=0;
                    byte[] pairs=MapLabelSamples.PAIRS[candidate.label(slot)];
                    for(int i=0;i<pairs.length;i+=4){
                        int x=candidate.xs[slot]+pairs[i],y=candidate.ys[slot]+pairs[i+1];
                        int a=value(stride,x,y),b=value(stride,x+pairs[i+2],y+pairs[i+3]);
                        ink+=a;bg+=b;if(a-b>=7)pos++;else if(b-a>=7)neg++;n++;
                    }
                    if(n==0)return null;
                    int state=MapButtonVisualState.classify(ink/n,bg/n,pos,neg,n);
                    if(state==MapButtonVisualState.UNKNOWN)return null;
                    candidate.enabled[slot]=state==MapButtonVisualState.ENABLED;
                }
                return candidate;
            }
        }
        return null;
    }
    private static int value(int stride,int x,int y){
        return pixels.get(((FIRST_Y+HEIGHT-1-y)*stride+x)*4+1)&255;
    }
    static Row current(){return owner==null?null:row;}
    static void click(Activity a,int label){
        Row r=current();
        if(r==null || !a.hasWindowFocus() || a.isFinishing() || SystemClock.uptimeMillis()-r.time>1200)return;
        for(int slot=0;slot<r.count;slot++)if(r.label(slot)==label){
            if(!r.enabled[slot])return;
            long t=SystemClock.uptimeMillis();
            final int x=r.xs[slot], y=r.ys[slot];
            MotionEvent down=MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,x,y,0);
            down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
            try { a.onTouchEvent(down); } finally { down.recycle(); }
            // Let the native renderer process the press before releasing it.
            ui.postDelayed(()->{
                Row current=current();
                boolean valid=a.hasWindowFocus() && !a.isFinishing() && current!=null
                        && current.width==r.width && current.count==r.count && current.route==r.route
                        && current.enabledForLabel(label)
                        && SystemClock.uptimeMillis()-current.time<=1200;
                MotionEvent end=MotionEvent.obtain(t,SystemClock.uptimeMillis(),
                        valid?MotionEvent.ACTION_UP:MotionEvent.ACTION_CANCEL,x,y,0);
                end.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
                try { a.onTouchEvent(end); } finally { end.recycle(); }
            },65);
            return;
        }
    }
}
