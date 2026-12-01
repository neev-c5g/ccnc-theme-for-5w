package dev.neev.ccnc_media;

import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.drawable.GradientDrawable;

/** Left and centre portion of the 1920-wide map bar; media owns its own window. */
final class RouteBarView extends LinearLayout {
    interface Actions {
        void back();
        void home();
        void menu();
        void cancelRoute();
        void arrivalDetails();
        void shortcut();
    }

    enum Placement { STOCK, KEEP_ARROW, REPLACE_ARROW, RIGHT }
    private final Actions actions;
    private final IconKey back,cancel,extra;
    private final TextView info,place;
    private final LinearLayout strip, placeRow;
    private final android.widget.ImageView placeIcon;
    private final RouteSymbol locationArrow = new RouteSymbol(2);
    private final RouteSymbol destinationFlag = new RouteSymbol(1);
    private final View divider;
    private final LinearLayout pointRow;
    private final TextView[] pointKeys=new TextView[4];
    private final Runnable updatePoints=new Runnable(){public void run(){
        MapPointActions.Row row=MapPointActions.current();
        pointRow.setVisibility(row==null?GONE:VISIBLE);
        strip.setVisibility(row==null?VISIBLE:GONE);
        pointKeys[1].setVisibility(row!=null && row.count==3?GONE:VISIBLE);
        postDelayed(this,180);
    }};
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();updatePoints.run();}
    @Override protected void onDetachedFromWindow(){removeCallbacks(updatePoints);super.onDetachedFromWindow();}
    private int swipePointer = -1;
    private float swipeX, swipeY;
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent event) {
        int action = event.getActionMasked();
        if (action == android.view.MotionEvent.ACTION_DOWN) {
            swipePointer = event.getPointerId(0);
            swipeX = event.getRawX();
            swipeY = event.getRawY();
        } else if (action == android.view.MotionEvent.ACTION_CANCEL ||
                   action == android.view.MotionEvent.ACTION_POINTER_DOWN) {
            swipePointer = -1;
        } else if (action == android.view.MotionEvent.ACTION_UP) {
            boolean single = event.getPointerCount() == 1 && event.getPointerId(0) == swipePointer;
            swipePointer = -1;
            if (single && getContext() instanceof android.app.Activity) {
                android.app.Activity owner = (android.app.Activity)getContext();
                android.util.DisplayMetrics metrics = new android.util.DisplayMetrics();
                owner.getWindowManager().getDefaultDisplay().getRealMetrics(metrics);
                if (WarmerSwipeMath.matches(swipeX, swipeY, event.getRawX(), event.getRawY(),
                        event.getEventTime()-event.getDownTime(), metrics.widthPixels, metrics.heightPixels)) {
                    android.view.MotionEvent cancel = android.view.MotionEvent.obtain(event);
                    cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);
                    try { super.dispatchTouchEvent(cancel); } finally { cancel.recycle(); }
                    WarmerSwipe.dispatchOnce(owner,event.getDownTime());
                    return true;
                }
            }
        }
        return super.dispatchTouchEvent(event);
    }
    private boolean guidanceActive;
    private Placement placement = Placement.STOCK;

    RouteBarView(Context context, Actions actions) {
        super(context);
        this.actions = actions;
        setGravity(Gravity.CENTER_VERTICAL);
        setClickable(true);
        setBackgroundColor(0xff35444e);
        back = button(this, "‹", "뒤로가기", 150, () -> {
            if (placement == Placement.KEEP_ARROW || placement == Placement.REPLACE_ARROW) actions.shortcut();
            else actions.back();
        });
        button(this, "⌂", "홈", 150, actions::home);
        button(this, "≡", "메뉴", 150, actions::menu);
        strip = new LinearLayout(context);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(44);
        bg.setColor(0xff283640);
        strip.setBackground(bg);
        LayoutParams capsule = new LayoutParams(0, 76, 1);
        capsule.setMargins(40, 0, 36, 0);
        addView(strip, capsule);
        cancel = button(strip, "×", "경로 취소", 70, actions::cancelRoute);
        info = label(strip, 294, 31);
        info.setOnClickListener(v -> actions.arrivalDetails());
        divider=new View(context);
        divider.setBackgroundColor(0x6691a2ac);
        strip.addView(divider,new LayoutParams(1,38));
        placeRow = new LinearLayout(context);
        placeRow.setGravity(Gravity.CENTER_VERTICAL);
        placeRow.setBaselineAligned(false);
        strip.addView(placeRow, new LayoutParams(0, -1, 1));
        placeIcon = new android.widget.ImageView(context);
        placeRow.addView(placeIcon, new LayoutParams(32, 32));
        place = label(placeRow, 0, 28);
        place.setIncludeFontPadding(false);
        place.setEllipsize(null);
        extra = button(strip, "", "추가 기능", 70, actions::shortcut);
        for(TextView key:new TextView[]{cancel,extra}){
            GradientDrawable circle=new GradientDrawable();
            circle.setColor(0xff485969);circle.setCornerRadius(40);
            key.setBackground(circle);key.getLayoutParams().height=68;
        }

        pointRow=new LinearLayout(context);
        pointRow.setGravity(Gravity.CENTER_VERTICAL);
        pointRow.setVisibility(GONE);
        LayoutParams panel=new LayoutParams(0,70,1);
        panel.setMargins(34,0,30,0);
        addView(pointRow,panel);
        String[] names={"목적지 설정","경유지 추가","위치 저장","주변 검색"};
        for(int i=0;i<names.length;i++){
            final int action=i;
            TextView key=label(pointRow,0,26);
            pointKeys[i]=key;
            key.setGravity(Gravity.CENTER);
            key.setText(names[i]);
            ((LayoutParams)key.getLayoutParams()).setMargins(4,0,4,0);
            GradientDrawable shape=new GradientDrawable();shape.setCornerRadius(35);
            shape.setColor(i==0?0xff257d89:0xff394854);
            key.setBackground(shape);
            key.setOnClickListener(v->MapPointActions.click((android.app.Activity)context,action));
        }
        MapPointActions.install(context.getClassLoader());
        configure(Placement.STOCK, 7, "");
    }

    private static final java.util.regex.Pattern UNITS=java.util.regex.Pattern.compile("km|m|AM|PM|%|시간|분");
    private static Typeface face;
    static Typeface regular(){
        if(face==null)try{face=Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf");}
        catch(RuntimeException unavailable){face=Typeface.create("devicedefault",Typeface.NORMAL);}
        return face;
    }
    private TextView label(LinearLayout row, int width, int size) {
        TextView v = row==placeRow ? new PlaceLabel(getContext()) : new TextView(getContext());
        v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size);
        v.setTypeface(regular());
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        v.setGravity(width == 0 ? Gravity.CENTER_VERTICAL | Gravity.LEFT : Gravity.CENTER);
        v.setTextColor(0xfff3f4f1);
        row.addView(v, new LayoutParams(width, -1, width == 0 ? 1 : 0));
        return v;
    }

    private static final class PlaceLabel extends TextView {
        private String previous="";
        private int previousWidth=-1;
        private long start;
        PlaceLabel(Context context){super(context);}
        @Override protected void onSizeChanged(int width,int height,int oldWidth,int oldHeight){
            super.onSizeChanged(width,height,oldWidth,oldHeight);
            if(width!=oldWidth){previousWidth=-1;invalidate();}
        }
        @Override protected void onDraw(android.graphics.Canvas canvas){
            int width=getWidth()-getPaddingLeft()-getPaddingRight();
            if(width<=0 || getLayout()==null)return;
            String text=getText().toString();
            long now=android.os.SystemClock.uptimeMillis();
            if(!text.equals(previous) || width!=previousWidth){
                previous=text;previousWidth=width;start=now;
            }
            float overflow=Math.max(getLayout().getLineWidth(0),getPaint().measureText(text))-width;
            if(overflow<=0){super.onDraw(canvas);return;}
            long travel=Math.min(6500L,Math.max(1L,Math.round(overflow*28)));
            long end=600+travel;
            long elapsed=(now-start)%(end+1200);
            float offset=overflow*Math.min(1f,Math.max(0f,(elapsed-600)/(float)travel));
            int save=canvas.save();
            canvas.clipRect(getPaddingLeft(),0,getWidth()-getPaddingRight(),getHeight());
            canvas.translate(getPaddingLeft()-offset,getBaseline()-getLayout().getLineBaseline(0));
            getLayout().draw(canvas);
            canvas.restoreToCount(save);
            postInvalidateDelayed(elapsed<600?600-elapsed:elapsed>=end?end+1200-elapsed:16);
        }
    }

    /** Uses the approved simulator SVG and its inline CSS dimensions, relative to the digit baseline. */
    private static final class BatterySpan extends android.text.style.ReplacementSpan {
        private final RouteSymbol symbol = new RouteSymbol(0);
        @Override public int getSize(android.graphics.Paint paint, CharSequence text, int start, int end,
                android.graphics.Paint.FontMetricsInt metrics) {
            return Math.round(paint.getTextSize() * (.64f + .28f));
        }
        @Override public void draw(android.graphics.Canvas canvas, CharSequence text, int start, int end,
                float x, int top, int baseline, int bottom, android.graphics.Paint paint) {
            float em = paint.getTextSize();
            int iconBottom = Math.round(baseline + .15f * em);
            int left = Math.round(x);
            symbol.setBounds(left, iconBottom - Math.round(1.1f * em), left + Math.round(.64f * em), iconBottom);
            symbol.draw(canvas);
        }
    }

    private static final class IconKey extends TextView {
        private RouteSymbol image;
        private int symbol=-1;
        IconKey(Context context){super(context);}
        void setSymbol(int type){
            if(type==symbol)return;
            symbol=type;image=new RouteSymbol(type);invalidate();
        }
        @Override protected void onDraw(android.graphics.Canvas canvas){
            if(image==null)return;
            int size=Math.min(34,Math.min(getWidth(),getHeight()));
            int left=(getWidth()-size)/2, top=(getHeight()-size)/2;
            image.setBounds(left,top,left+size,top+size);image.draw(canvas);
        }
    }

    private IconKey button(LinearLayout row,String glyph,String name,int width,Runnable action){
        IconKey v=new IconKey(getContext());
        v.setSymbol("홈".equals(name)?3:"메뉴".equals(name)?4:"뒤로가기".equals(name)?5:"경로 취소".equals(name)?6:7);
        row.addView(v,new LayoutParams(width,-1));
        v.setContentDescription(name);
        v.setOnClickListener(ignored->action.run());
        return v;
    }
    void configure(Placement mode, int symbol, String actionName) {
        placement = mode;
        back.setSymbol(mode==Placement.REPLACE_ARROW?symbol:5);
        back.setContentDescription(mode == Placement.REPLACE_ARROW || mode == Placement.KEEP_ARROW ? actionName : "뒤로가기");
        extra.setSymbol(symbol);
        extra.setContentDescription(actionName);
        extra.setVisibility(mode == Placement.RIGHT ? View.VISIBLE : View.GONE);
        place.requestLayout();place.invalidate();
    }

    void theme(boolean light){
        setBackgroundColor(light?0xff50616d:0xff26343e);
        for(int i=0;i<pointKeys.length;i++)((GradientDrawable)pointKeys[i].getBackground()).setColor(i==0?(light?0xff257d89:0xff296a77):(light?0xff394854:0xff1c2934));
        ((GradientDrawable)strip.getBackground()).setColor(light?0xff394854:0xff1c2934);
    }

    @Override protected void onMeasure(int w,int h){
        int width=MeasureSpec.getSize(w);
        // Match the simulator's strip margin and inner place inset for current location.
        float screen=width/(1f-BottomBarLayout.MEDIA_FRACTION);
        LayoutParams capsule=(LayoutParams)strip.getLayoutParams();
        capsule.setMargins(Math.round(screen*.032f),0,width - Math.round(screen*1401f/1920f),0);
        int height=MeasureSpec.getSize(h);
        capsule.height=Math.round(height*.89f);
        place.setPadding(Math.round(screen*.01f),0,0,4);
        int circle=Math.round(capsule.height*.92f), gap=Math.round(screen*.0045f);
        int inset=Math.round(screen*.002f);
        strip.setPadding(inset,0,inset,0);
        placeRow.setPadding(Math.round(screen*(guidanceActive?.0135f:.022f)),0,Math.round(screen*.0115f),0);
        for(TextView key:new TextView[]{cancel,extra}){
            LayoutParams circleParams=(LayoutParams)key.getLayoutParams();
            circleParams.width=circleParams.height=circle;
            circleParams.setMargins(key==extra?gap:0,0,key==cancel?gap:0,0);
        }
        for(int i=0;i<3;i++)getChildAt(i).getLayoutParams().width=Math.round(screen*.08f);
        info.getLayoutParams().width=Math.round(screen*.164f);
        super.onMeasure(w,h);
    }
    void showRoute(boolean guidance, String arrival, String location,boolean battery,boolean destination) {
        divider.setVisibility(guidance?VISIBLE:GONE);
        cancel.setVisibility(guidance ? View.VISIBLE : View.GONE);
        info.setVisibility(guidance ? View.VISIBLE : View.GONE);
        android.text.SpannableString styled=new android.text.SpannableString(battery ? "\ufffc" + arrival : arrival);
        if (battery) {
            styled.setSpan(new BatterySpan(), 0, 1,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        java.util.regex.Matcher units=UNITS.matcher(styled);
        while(units.find()) styled.setSpan(new android.text.style.RelativeSizeSpan(.74f),units.start(),units.end(),33);
        info.setText(styled);
        if(guidanceActive!=guidance){
            guidanceActive=guidance;
            requestLayout();
        }
        if (!TextUtils.equals(place.getText(), location)) place.setText(location);

        place.setTranslationY(destination ? 0f : 2f);
        placeIcon.setImageDrawable(destination ? destinationFlag : locationArrow);
    }
}
