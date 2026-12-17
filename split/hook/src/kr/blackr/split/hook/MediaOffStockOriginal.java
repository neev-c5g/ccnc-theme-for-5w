package kr.blackr.split.hook;

import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** A narrowly identified OEM Media Off OSD, not the ordinary split widget. */
final class MediaOffStockOriginal implements MediaOffNoticeLease.Original {
    private final Object off, osd;
    private final Field owner, partial, full;
    private final Method getView, isShowing;
    private final View window, content;
    private final ViewGroup host;
    private float savedAlpha;
    private Drawable savedBackground;
    private boolean alphaOwned, backgroundOwned;

    private MediaOffStockOriginal(Object off, Object osd, Field owner, Field partial, Field full,
            Method getView, Method isShowing, View window, View content, ViewGroup host) {
        this.off=off;this.osd=osd;this.owner=owner;this.partial=partial;this.full=full;
        this.getView=getView;this.isShowing=isShowing;this.window=window;this.content=content;this.host=host;
    }

    /** Return null on any unverified layout, identity, signature, or priority condition. */
    static MediaOffStockOriginal identify(Object off, View window) {
        if(off==null || window==null || !"com.mobis.splitscreen.right.q".equals(off.getClass().getName()))return null;
        try {
            Class<?> type=off.getClass();
            Class<?> osdType=Class.forName("com.mobis.splitscreen.right.r.i",false,type.getClassLoader());
            Field owner=null;
            for(Class<?> c=type;c!=null;c=c.getSuperclass()) for(Field f:c.getDeclaredFields()) {
                if(Modifier.isStatic(f.getModifiers()) || f.getType()!=osdType)continue;
                f.setAccessible(true);
                if(f.get(off)==null)continue;
                if(owner!=null)return null;
                owner=f;
            }
            if(owner==null)return null;
            Object osd=owner.get(off);
            // Stock q inherits these public volatile views from SplitScreenView
            // (k); getDeclaredField on q alone cannot find them on the vehicle.
            Field partial=type.getField("va"),full=type.getField("vb");
            if(partial.getType()!=View.class || full.getType()!=View.class
                    || Modifier.isStatic(partial.getModifiers()) || Modifier.isStatic(full.getModifiers()))return null;
            partial.setAccessible(true);full.setAccessible(true);
            Method getView=osdType.getMethod("getView"),isShowing=osdType.getMethod("isOsdShowing");
            if(getView.getReturnType()!=View.class || isShowing.getReturnType()!=Boolean.TYPE
                    || Modifier.isStatic(getView.getModifiers()) || Modifier.isStatic(isShowing.getModifiers()))return null;
            Object current=getView.invoke(osd);
            if(!(current instanceof View) || (current!=partial.get(off) && current!=full.get(off)))return null;
            View content=(View)current;
            if(!(content.getParent() instanceof ViewGroup))return null;
            ViewGroup host=(ViewGroup)content.getParent();
            MediaOffStockOriginal result=new MediaOffStockOriginal(off,osd,owner,partial,full,getView,isShowing,window,content,host);
            return result.isCurrent()?result:null;
        } catch(Exception | LinkageError ignored) { return null; }
    }

    ViewGroup host(){return host;}
    boolean same(MediaOffStockOriginal other){return other!=null && off==other.off && osd==other.osd
            && window==other.window && host==other.host && content==other.content;}

    @Override public boolean isCurrent() {
        try {
            if(owner.get(off)!=osd || !Boolean.TRUE.equals(isShowing.invoke(osd)) || getView.invoke(osd)!=content
                    || (content!=partial.get(off) && content!=full.get(off)) || content.getParent()!=host
                    || host.getChildCount()!=1 || host.getChildAt(0)!=content || !window.isAttachedToWindow()
                    || !window.isShown() || !host.isAttachedToWindow() || !host.isShown() || !content.isShown())return false;
            int id=host.getResources().getIdentifier("osd_view","id","com.mobis.splitscreen.right");
            if(id==0 || host.getId()!=id || host.getWidth()!=640 || host.getHeight()!=720
                    || window.getWidth()!=644 || window.getHeight()!=720
                    || !(window.getLayoutParams() instanceof WindowManager.LayoutParams))return false;
            WindowManager.LayoutParams p=(WindowManager.LayoutParams)window.getLayoutParams();
            if(p.type!=2046 || p.x!=1276 || p.y!=0 || p.width!=644
                    || (p.height!=720 && p.height!=ViewGroup.LayoutParams.MATCH_PARENT))return false;
            if(window.findViewById(id)!=host)return false;
            if(content.getWidth()!=640 || content.getHeight()!=720)return false;
            int[] windowXY=new int[2],hostXY=new int[2],contentXY=new int[2];
            window.getLocationOnScreen(windowXY);host.getLocationOnScreen(hostXY);content.getLocationOnScreen(contentXY);
            if(windowXY[0]!=1276 || windowXY[1]!=0 || hostXY[0]!=1280 || hostXY[1]!=0
                    || contentXY[0]!=1280 || contentXY[1]!=0)return false;
            Rect windowRect=new Rect(),hostRect=new Rect(),contentRect=new Rect();
            if(!window.getGlobalVisibleRect(windowRect) || !host.getGlobalVisibleRect(hostRect)
                    || !content.getGlobalVisibleRect(contentRect))return false;
            // On the vehicle's Android 4 build these rectangles are window-local
            // even though getLocationOnScreen uses full display coordinates.
            // Some Android builds report screen coordinates instead. Require
            // one consistent convention for all three views and exact bounds.
            return (rect(windowRect,0,0,644,720) && rect(hostRect,4,0,644,720)
                    && rect(contentRect,4,0,644,720))
                    || (rect(windowRect,1276,0,1920,720) && rect(hostRect,1280,0,1920,720)
                    && rect(contentRect,1280,0,1920,720));
        } catch(Exception | LinkageError ignored) { return false; }
    }

    private static boolean rect(Rect r,int left,int top,int right,int bottom){
        return r.left==left && r.top==top && r.right==right && r.bottom==bottom;
    }

    @Override public boolean hide() {
        if(alphaOwned || backgroundOwned || !isCurrent() || !(content.getAlpha()>0f))return false;
        savedAlpha=content.getAlpha();savedBackground=host.getBackground();
        try {
            if(savedBackground!=null){backgroundOwned=true;host.setBackground(null);}
            alphaOwned=true;content.setAlpha(0f);
            return content.getAlpha()==0f && (savedBackground==null || host.getBackground()==null);
        } catch(RuntimeException | LinkageError failed) {restore();return false;}
    }

    @Override public void restore() {
        try {if(alphaOwned && content.getAlpha()==0f)content.setAlpha(savedAlpha);} catch(RuntimeException | LinkageError ignored) {}
        try {if(backgroundOwned && host.getBackground()==null)host.setBackground(savedBackground);} catch(RuntimeException | LinkageError ignored) {}
        alphaOwned=false;backgroundOwned=false;savedBackground=null;
    }
}
