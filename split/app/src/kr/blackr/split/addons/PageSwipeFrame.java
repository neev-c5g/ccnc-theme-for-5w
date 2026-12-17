package kr.blackr.split.addons;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import java.util.ArrayList;

/**
 * Intercepts only decisive swipes; taps remain with the add-on's controls. Up/down changes the page.
 * Left/right changes the page's own screen (1, 2, …) as the stock widgets do (the user 2026-12-16): the page
 * marks its controls with the content descriptions {@link #NEXT} and {@link #PREVIOUS}, which are clicked.
 */
public final class PageSwipeFrame extends FrameLayout {
    public static final String NEXT="split.sub.next", PREVIOUS="split.sub.previous";
    public interface OnPage { boolean onMove(int delta); }
    private final float slop; private OnPage listener;private float x,y;private int pointer=-1;private boolean intercept,sideways;
    public PageSwipeFrame(Context c){super(c);slop=Math.max(24f,ViewConfiguration.get(c).getScaledTouchSlop()*2f);}
    public void setOnPage(OnPage listener){this.listener=listener;}
    private void drag(float dy){if(getChildCount()>0){View child=getChildAt(0);child.animate().cancel();child.setTranslationY(Math.max(-getHeight(),Math.min(getHeight(),dy)));}}
    private void slide(float dx){if(getChildCount()>0){View child=getChildAt(0);child.animate().cancel();child.setTranslationX(Math.max(-getWidth()/3f,Math.min(getWidth()/3f,dx*.5f)));}}
    private View control(String name){
        if(getChildCount()==0)return null;
        ArrayList<View> found=new ArrayList<View>();
        getChildAt(0).findViewsWithText(found,name,View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
        for(View v:found)if(v.isShown()&&v.isClickable())return v;
        return null;
    }
    private boolean hasScreens(){return control(NEXT)!=null||control(PREVIOUS)!=null;}
    /** Decides the gesture from the movement so far; true once it belongs to this frame. */
    private boolean decide(float dx,float dy){
        if(Math.abs(dy)>=slop&&Math.abs(dy)>Math.abs(dx)*1.5f){intercept=true;sideways=false;return true;}
        if(Math.abs(dx)>=slop&&Math.abs(dx)>Math.abs(dy)*1.5f&&hasScreens()){intercept=true;sideways=true;return true;}
        return false;
    }
    @Override public boolean onInterceptTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN: pointer=e.getPointerId(0);x=e.getX();y=e.getY();intercept=false;sideways=false;return false;
            case MotionEvent.ACTION_POINTER_DOWN: case MotionEvent.ACTION_CANCEL: pointer=-1;intercept=false;return false;
            case MotionEvent.ACTION_MOVE:
                int i=e.findPointerIndex(pointer);if(i<0)return false;
                float dx=e.getX(i)-x,dy=e.getY(i)-y;
                if(decide(dx,dy)){if(sideways)slide(dx);else drag(dy);return true;}return false;
            case MotionEvent.ACTION_UP: pointer=-1;return false;
            default:return false;
        }
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN){pointer=e.getPointerId(0);x=e.getX();y=e.getY();intercept=false;sideways=false;return true;}
        if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&!intercept){int i=e.findPointerIndex(pointer);if(i>=0)decide(e.getX(i)-x,e.getY(i)-y);return true;}
        if(!intercept){if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL)pointer=-1;return true;}
        if(e.getActionMasked()==MotionEvent.ACTION_MOVE){int i=e.findPointerIndex(pointer);if(i>=0){if(sideways)slide(e.getX(i)-x);else drag(e.getY(i)-y);}return true;}
        if(e.getActionMasked()==MotionEvent.ACTION_UP){
            int i=e.findPointerIndex(pointer);View child=getChildCount()>0?getChildAt(0):null;
            if(sideways){
                float dx=i>=0?e.getX(i)-x:0;View target=Math.abs(dx)>=slop?control(dx<0?NEXT:PREVIOUS):null;
                boolean changed=target!=null&&target.performClick();
                if(child!=null){child.animate().cancel();if(changed)child.setTranslationX(dx<0?getWidth()/3f:-getWidth()/3f);child.animate().translationX(0).setDuration(200).start();}
            }else{
                float dy=i>=0?e.getY(i)-y:0;boolean changed=listener!=null&&Math.abs(dy)>=slop&&listener.onMove(dy<0?1:-1);
                if(child!=null){child.animate().cancel();if(changed)child.setTranslationY(dy<0?Math.max(1,getHeight()) : -Math.max(1,getHeight()));child.animate().translationY(0).setDuration(220).start();}
            }
            pointer=-1;intercept=false;sideways=false;return true;
        }
        if(e.getActionMasked()==MotionEvent.ACTION_CANCEL||e.getActionMasked()==MotionEvent.ACTION_POINTER_DOWN){if(getChildCount()>0){View c=getChildAt(0);c.animate().translationY(0).translationX(0).setDuration(160).start();}pointer=-1;intercept=false;sideways=false;return true;}
        return true;
    }
}
