package kr.blackr.split.hook;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.ResultReceiver;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Draw-confirmed replacement for identified stock air-circulation notices. */
final class AirBlockNotice {
    static final long DISPLAY_MS=4750;
    static final String TEXT="쾌적한 실내 환경을 위해 외부 공기를 차단합니다.";
    static final String TUNNEL="터널에 진입하여 외부 공기를 차단합니다.";
    static final String TUNNEL_WINDOWS="터널에 진입하여 외부 공기를 차단합니다. 창문이 닫힙니다.";
    static final String SMART_VENT="지능형 공기 순환이 시작됩니다.";
    static final String AIR_BLOCK_WINDOWS="쾌적한 실내 환경을 위해 창문을 닫고 외부 공기를 차단합니다.";
    static final String WASHER="와셔액 냄새 유입을 줄이기 위해 내부 공기 순환 모드로 전환합니다.";
    static boolean supports(String message){
        return TEXT.equals(message)||TUNNEL.equals(message)||TUNNEL_WINDOWS.equals(message)||SMART_VENT.equals(message)
                ||AIR_BLOCK_WINDOWS.equals(message)||WASHER.equals(message);
    }
    /**
     * the user 2026-12-18: every notice is its own window over whatever is on screen, so this card no longer
     * needs the split widget to be open. The host answers with the banner layout when a card may show
     * (not in reverse, not under a full-screen priority screen), otherwise null and the stock notice stays.
     */
    interface Host { BluetoothConnectionNotice.Layout ready(); }
    private final Handler ui;
    private final Host host;
    private final android.content.Context context;
    private android.widget.FrameLayout shell;
    private BluetoothNoticeWindow port;
    private LinearLayout card;
    private volatile long current;
    private boolean confirmQueued,ackSent;
    AirBlockNotice(Handler ui,android.content.Context context,Host host){this.ui=ui;this.context=context;this.host=host;}
    void receive(int code,Bundle request){
        if(request==null)return;
        long id=request.getLong("id",0);
        if(code==2){if(id==current)clear();return;}
        final String message=request.getString("text");
        if(code!=1 || id<=0 || !supports(message))return;
        long expires=request.getLong("expires",0), now=SystemClock.elapsedRealtime();
        if(expires<=now || expires-now>1000)return;
        final ResultReceiver reply=request.getParcelable("reply");
        if(reply==null)return;
        final BluetoothConnectionNotice.Layout layout=host.ready();
        if(context==null || layout==null || !layout.valid())return;
        final int[] bounds=BluetoothConnectionNotice.bannerGeometry(layout);
        if(bounds==null)return;
        clear();current=id;
        final long shownAt=SystemClock.elapsedRealtime();
        final boolean lightMode=layout.light;
        final int corner=layout.rounded?BluetoothConnectionNotice.CORNER:0;
        card=new LinearLayout(context){
            final Paint timerPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void dispatchDraw(Canvas canvas){
                super.dispatchDraw(canvas);
                // Same time-left bar as the other banners.
                if(current==id)BluetoothConnectionNotice.drawTimer(this,canvas,timerPaint,shownAt,DISPLAY_MS,
                        BluetoothConnectionNotice.timerColor(lightMode),corner);
                if(current==id&&!ackSent&&!confirmQueued){
                    confirmQueued=true;
                    ui.post(()->{if(current!=id)return;confirmQueued=false;confirm(id,expires,reply);});
                }
            }
        };
        boolean light=lightMode;
        final int iconColor=UiColors.accent(light);
        View icon=new View(context){
            private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);paint.setColor(iconColor);
                float sx=getWidth()/24f,sy=getHeight()/24f;
                canvas.drawCircle(8*sx,9*sy,4*sx,paint);canvas.drawCircle(17*sx,11*sy,2*sx,paint);canvas.drawCircle(13*sx,17*sy,3*sx,paint);}
        };
        // Same banner place and size as the other notices, in its own card-sized window.
        BluetoothConnectionNotice.fillBanner(card,icon,"공조",message,light,layout.rounded);
        final int width=bounds[2]-bounds[0],height=BluetoothConnectionNotice.fitHeight(card,width);
        card.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        card.layout(0,0,width,height);
        // Drops in from the top; the stock notice stays until a visible frame is acknowledged.
        card.setTranslationY(-height);
        try{
            shell=new android.widget.FrameLayout(context);
            shell.addView(card,new android.widget.FrameLayout.LayoutParams(width,height));
            port=new BluetoothNoticeWindow(context);
            if(!port.attachPassive(shell,1280+bounds[0],bounds[1],width,height)){clear();return;}
            card.animate().translationY(0).setDuration(200).start();card.invalidate();
        }catch(RuntimeException | LinkageError failure){clear();return;}
        ui.postDelayed(()->{
            if(current!=id||card==null)return;
            final View exiting=card;
            exiting.animate().translationY(-(height+40)).setDuration(220)
                    .withEndAction(()->{if(current==id && card==exiting)clear();}).start();
        },DISPLAY_MS);
    }
    private void confirm(long id,long expires,ResultReceiver reply){
        if(ackSent)return;
        Rect visible=new Rect();
        if(current!=id||card==null||host.ready()==null||SystemClock.elapsedRealtime()>=expires){
            if(current==id)clear();return;
        }
        if(!card.isShown()||!card.getGlobalVisibleRect(visible)||visible.isEmpty())return;
        // A clipped sliver during the slide-in is not a readable replacement.
        // Wait for another drawn frame instead of prematurely suppressing stock.
        if(visible.right-visible.left<Math.min(card.getWidth(),120))return;
        ackSent=true;
        Bundle ack=new Bundle();ack.putLong("id",id);
        // Do not perform a cross-process binder transaction on the drawing thread.
        new Thread(()->{try{if(current==id && SystemClock.elapsedRealtime()<expires)reply.send(1,ack);}catch(RuntimeException ignored){}},"air-notice-ack").start();
    }
    void validate(){if(current!=0 && host.ready()==null)clear();}
    void clear(){
        if(card!=null)card.animate().cancel();
        if(port!=null&&shell!=null)try{port.remove(shell);}catch(RuntimeException | LinkageError ignored){}
        shell=null;port=null;card=null;current=0;confirmQueued=false;ackSent=false;
    }
}
