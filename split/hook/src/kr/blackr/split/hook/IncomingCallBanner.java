package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Incoming call as a top banner (2026-12-15, the user): caller, "받기" and "끊기".
 * The buttons run the same stock answer/reject path the split phone card uses;
 * once answered the split widget shows the call. Stays until the call stops
 * ringing (no timer, no swipe). UI thread only.
 */
final class IncomingCallBanner {
    private final Context context;
    private final Handler ui;
    private final BluetoothConnectionNotice.WindowPort windows;
    private FrameLayout root;
    private LinearLayout card;
    private TextView callerView;
    private BluetoothConnectionNotice.Layout layout;
    private Runnable answer,reject;
    private long generation;
    private boolean visible,renderQueued;

    IncomingCallBanner(Context context,Handler ui,BluetoothConnectionNotice.WindowPort windows){
        if(context==null || ui==null || windows==null)throw new IllegalArgumentException();
        this.context=context;this.ui=ui;this.windows=windows;
    }
    /** True once the banner has been fully drawn on screen. */
    boolean visible(){return root!=null && visible;}
    boolean showing(){return root!=null;}

    /** Show or update. Returns false (and removes the banner) when it cannot be shown. */
    boolean show(BluetoothConnectionNotice.Layout requested,String caller,Runnable onAnswer,Runnable onReject){
        if(requested==null || !requested.valid()){clear();return false;}
        String name=caller==null||caller.trim().isEmpty()?"알 수 없는 번호":caller.trim();
        answer=onAnswer;reject=onReject;
        if(root!=null && layout!=null && layout.same(requested)){
            if(!name.contentEquals(callerView.getText()))callerView.setText(name);
            return true;
        }
        clear();
        final int[] bounds=BluetoothConnectionNotice.bannerGeometry(requested);
        if(bounds==null)return false;
        final long id=++generation;
        layout=requested;
        final boolean light=requested.light;
        FrameLayout nextRoot=new FrameLayout(context);
        final LinearLayout nextCard=new LinearLayout(context){
            @Override protected void dispatchDraw(Canvas canvas){
                super.dispatchDraw(canvas);
                if(id==generation && !visible && !renderQueued){
                    renderQueued=true;
                    ui.post(()->{if(id!=generation)return;renderQueued=false;confirm(id);});
                }
            }
        };
        nextCard.setOrientation(LinearLayout.HORIZONTAL);nextCard.setGravity(Gravity.CENTER_VERTICAL);nextCard.setPadding(26,20,22,20);
        GradientDrawable background=new GradientDrawable();UiColors.card(background,light);
        background.setCornerRadius(requested.rounded?BluetoothConnectionNotice.CORNER:0);nextCard.setBackground(background);
        LinearLayout column=new LinearLayout(context);column.setOrientation(LinearLayout.VERTICAL);column.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams columnParams=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f);
        nextCard.addView(column,columnParams);
        TextView heading=new TextView(context);heading.setText("전화 수신");heading.setSingleLine(true);heading.setGravity(Gravity.LEFT);
        heading.setTextColor(UiColors.sub(light));heading.setTextSize(TypedValue.COMPLEX_UNIT_PX,23f);
        column.addView(heading,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView who=new TextView(context);who.setText(name);who.setSingleLine(true);who.setGravity(Gravity.LEFT);
        who.setTextColor(UiColors.text(light));who.setTextSize(TypedValue.COMPLEX_UNIT_PX,32f);
        LinearLayout.LayoutParams whoParams=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        whoParams.topMargin=4;column.addView(who,whoParams);
        // Answer (green handset) first, then end (red handset turned down) on the right.
        nextCard.addView(button("받기",0xff2f87b4,0f,()->{if(id==generation && answer!=null)answer.run();}),buttonParams(14));
        nextCard.addView(button("끊기",0xffe5484d,135f,()->{if(id==generation && reject!=null)reject.run();}),buttonParams(16));
        FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(bounds[2]-bounds[0],bounds[3]-bounds[1]);
        nextRoot.addView(nextCard,pos);
        root=nextRoot;card=nextCard;callerView=who;
        try{
            if(!windows.attachTouchable(nextRoot,1280+bounds[0],bounds[1],pos.width,pos.height)){clear();return false;}
            nextCard.setTranslationY(-(bounds[3]+8));
            nextCard.animate().translationY(0).setDuration(240).withEndAction(()->{
                if(id==generation && card==nextCard)nextCard.invalidate();
            }).start();
            return true;
        }catch(RuntimeException | LinkageError failure){clear();return false;}
    }
    /** Round icon button with a handset; rotation 135 draws the "end call" handset. */
    private View button(String label,final int color,final float rotation,Runnable action){
        View b=new View(context){
            private final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas){
                super.onDraw(canvas);
                float w=getWidth(),h=getHeight(),r=Math.min(w,h)/2f;
                paint.setColor(color);canvas.drawCircle(w/2f,h/2f,r,paint);
                paint.setColor(0xffffffff);
                int save=canvas.save();
                float size=r*1.05f;
                canvas.translate(w/2f-size/2f,h/2f-size/2f);canvas.scale(size/24f,size/24f);
                canvas.rotate(rotation,12f,12f);
                canvas.drawPath(HANDSET,paint);
                canvas.restoreToCount(save);
            }
        };
        b.setContentDescription(label);
        b.setOnClickListener(v->action.run());
        return b;
    }
    /** Handset in a 24x24 box (Material "call" outline, Apache 2.0). */
    private static final android.graphics.Path HANDSET=handset();
    private static android.graphics.Path handset(){
        android.graphics.Path p=new android.graphics.Path();
        p.moveTo(20.01f,15.38f);
        p.cubicTo(18.78f,15.38f,17.59f,15.18f,16.48f,14.82f);
        p.cubicTo(16.13f,14.70f,15.74f,14.79f,15.47f,15.06f);
        p.lineTo(13.90f,17.03f);
        p.cubicTo(11.07f,15.68f,8.42f,13.13f,7.01f,10.20f);
        p.lineTo(8.96f,8.54f);
        p.cubicTo(9.23f,8.26f,9.31f,7.87f,9.20f,7.52f);
        p.cubicTo(8.83f,6.41f,8.64f,5.22f,8.64f,3.99f);
        p.cubicTo(8.64f,3.45f,8.19f,3.00f,7.65f,3.00f);
        p.lineTo(4.19f,3.00f);
        p.cubicTo(3.65f,3.00f,3.00f,3.24f,3.00f,3.99f);
        p.cubicTo(3.00f,13.28f,10.73f,21.00f,20.01f,21.00f);
        p.cubicTo(20.72f,21.00f,21.00f,20.37f,21.00f,19.82f);
        p.lineTo(21.00f,16.37f);
        p.cubicTo(21.00f,15.83f,20.55f,15.38f,20.01f,15.38f);
        p.close();
        return p;
    }
    private static LinearLayout.LayoutParams buttonParams(int left){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(84,84);p.leftMargin=left;return p;
    }
    private void confirm(long id){
        if(id!=generation || visible || root==null || card==null)return;
        Rect a=new Rect(),b=new Rect();
        if(!root.isAttachedToWindow() || !root.isShown() || !card.isAttachedToWindow()
                || card.getVisibility()!=View.VISIBLE || Math.abs(card.getTranslationY())>1f
                || !card.getGlobalVisibleRect(a) || !root.getGlobalVisibleRect(b) || !a.intersect(b)
                || a.right-a.left<card.getWidth()-1 || a.bottom-a.top<card.getHeight()-1)return;
        visible=true;
    }
    void clear(){
        generation++;FrameLayout old=root;LinearLayout oldCard=card;
        root=null;card=null;callerView=null;layout=null;answer=null;reject=null;visible=false;renderQueued=false;
        if(oldCard!=null)try{oldCard.animate().cancel();}catch(RuntimeException ignored){}
        if(old!=null)try{windows.remove(old);}catch(RuntimeException | LinkageError ignored){}
    }
}
