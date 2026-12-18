package kr.blackr.split.hook;

import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import kr.blackr.split.media.MediaCard;

/** A detached Media Off replacement surface. Not connected to any OEM event. */
final class MediaOffNoticeSurface implements MediaOffNoticeLease.Surface {
    private final ViewGroup host;
    private final Handler ui;
    private final int railWidth,panelHeight,color;
    private final boolean rounded,light;
    private CardHost card;
    private Runnable rendered;
    private boolean callbackQueued;
    MediaOffNoticeSurface(ViewGroup host,Handler ui,int railWidth,int panelHeight,
            boolean rounded,boolean light,int color){
        this.host=host;this.ui=ui;this.railWidth=railWidth;this.panelHeight=panelHeight;
        this.rounded=rounded;this.light=light;this.color=color;
    }
    @Override public boolean attach(Runnable callback){
        if(card!=null || callback==null || host==null || !host.isShown() || !host.isAttachedToWindow())return false;
        // The candidate overlay must fill the right-hand OEM surface at its
        // settled screen position. A same-sized view in another window, or a
        // host still sliding in, is not sufficient evidence to replace it.
        int[] location=new int[2];host.getLocationOnScreen(location);
        if(location[0]!=1280 || location[1]!=0)return false;
        int[] bounds=AirCleaningNotice.panelGeometry(host.getWidth(),host.getHeight(),railWidth,panelHeight,rounded);
        if(bounds==null)return false;
        int width=bounds[2]-bounds[0],height=bounds[3]-bounds[1];
        rendered=callback;
        CardHost next=new CardHost(host,rounded);
        MediaCard content=new MediaCard(host.getContext(),light,color);
        content.setSourceMode(0,true);
        next.addView(content,new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        next.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        next.layout(bounds[0],bounds[1],bounds[2],bounds[3]);
        card=next;
        try{
            host.getOverlay().add(next);
            next.setTranslationX(width+railWidth);
            // Translation can be composited without another dispatchDraw. Ask
            // for a frame after the animation settles so the lease can confirm
            // the entire replacement is visible before hiding the OEM view.
            next.animate().translationX(0).setDuration(240).withEndAction(()->{
                if(card==next)next.invalidate();
            }).start();
            return true;
        }catch(RuntimeException failure){remove();return false;}
    }
    @Override public boolean isReadable(){
        CardHost current=card;
        if(current==null || !host.isShown() || !host.isAttachedToWindow()
                // ViewOverlay children can be attached and visibly drawn while
                // isShown() returns false because the overlay has no ordinary
                // View parent. Check the host, visibility and drawn bounds instead.
                || !current.isAttachedToWindow()
                || host.getVisibility()!=View.VISIBLE || current.getVisibility()!=View.VISIBLE
                || !(host.getAlpha()>=0.99f) || !(current.getAlpha()>=0.99f)
                || !(Math.abs(current.getTranslationX())<=1f))return false;
        int[] location=new int[2];host.getLocationOnScreen(location);
        if(location[0]!=1280 || location[1]!=0)return false;
        Rect visible=new Rect(),available=new Rect();
        return current.getGlobalVisibleRect(visible) && host.getGlobalVisibleRect(available)
                && visible.intersect(available) && visible.right-visible.left>=current.getWidth()-1
                && visible.bottom-visible.top>=current.getHeight()-1;
    }
    @Override public void remove(){
        CardHost old=card;card=null;rendered=null;callbackQueued=false;
        if(old!=null){old.animate().cancel();try{host.getOverlay().remove(old);}catch(RuntimeException ignored){}}
    }
    private final class CardHost extends FrameLayout {
        private final boolean roundedCard;
        private final Path clip=new Path();
        CardHost(ViewGroup owner,boolean roundedCard){super(owner.getContext());this.roundedCard=roundedCard;}
        @Override protected void dispatchDraw(Canvas canvas){
            int save=canvas.save();
            if(roundedCard){clip.reset();clip.addRoundRect(new RectF(0,0,getWidth(),getHeight()),BluetoothConnectionNotice.WIDGET_CORNER,BluetoothConnectionNotice.WIDGET_CORNER,Path.Direction.CW);canvas.clipPath(clip);}
            super.dispatchDraw(canvas);canvas.restoreToCount(save);
            if(card==this && rendered!=null && !callbackQueued){
                callbackQueued=true;final CardHost drawn=this;
                ui.post(()->{callbackQueued=false;if(card==drawn && rendered!=null)rendered.run();});
            }
        }
    }
}
