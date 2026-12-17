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
final class RouteBarView extends LinearLayout implements MapPointActions.Listener {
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
    private final MapPointEdgeCover pointEdge=new MapPointEdgeCover(this);
    private final TextView[] pointKeys=new TextView[4];
    private static final String[] ACTION_NAMES={"목적지 설정","경유지 추가","위치 저장","주변 검색","안내 시작","경유지 추가","경로 탐색 옵션"};
    private final Runnable updatePoints=new Runnable(){public void run(){
        updatePointViews();postDelayed(this,180);
    }};
    private void updatePointViews(){
        MapPointActions.Row row=MapPointActions.current();
        boolean preparing=MapPointActions.isPointPreparing();
        boolean show=row!=null||preparing;
        pointEdge.sync(show,row);
        pointRow.setVisibility(show?VISIBLE:GONE);
        strip.setVisibility(show?GONE:VISIBLE);
        if(show)for(int i=0;i<pointKeys.length;i++){
            TextView key=pointKeys[i];
            if(row!=null&&i>=row.count){key.setVisibility(GONE);continue;}
            int id=row==null?i:row.route ? newRouteAction(i) : row.label(i);
            key.setVisibility(VISIBLE);
            boolean enabled=row!=null&&row.enabledForLabel(id);
            key.setEnabled(enabled);
            key.setAlpha(enabled?1f:.42f);
            key.setContentDescription(ACTION_NAMES[id]+(enabled?"":" 사용 불가"));
            if(!Integer.valueOf(id).equals(key.getTag())){
                key.setTag(Integer.valueOf(id));
                if(id==4){
                    android.text.SpannableString label=new android.text.SpannableString("\ufffc  "+ACTION_NAMES[id]);
                    RouteSymbol arrow=new RouteSymbol(2);
                    arrow.setBounds(0,0,24,24);
                    label.setSpan(new android.text.style.ImageSpan(arrow,android.text.style.ImageSpan.ALIGN_BOTTOM),0,1,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    key.setText(label);
                }else key.setText(ACTION_NAMES[id]);
            }
        }
    }
    // Stock hit targets use start, waypoint, options. ccNC presents options before waypoint.
    private static int newRouteAction(int slot){return slot==0?4:slot==1?6:5;}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();MapPointActions.setListener(this);updatePoints.run();}
    @Override protected void onDetachedFromWindow(){removeCallbacks(updatePoints);MapPointActions.clearListener(this);pointEdge.clear();super.onDetachedFromWindow();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility!=VISIBLE&&pointEdge!=null)pointEdge.clear();}
    @Override protected void onVisibilityChanged(View changed,int visibility){super.onVisibilityChanged(changed,visibility);if(visibility!=VISIBLE&&pointEdge!=null)pointEdge.clear();}
    @Override public void onPointStateChanged(){updatePointViews();}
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
        for(IconKey key:new IconKey[]{cancel,extra}){
            key.setCircleColor(0xff485969);key.getLayoutParams().height=68;
        }

        pointRow=new LinearLayout(context);
        pointRow.setGravity(Gravity.CENTER_VERTICAL);
        pointRow.setVisibility(GONE);
        LayoutParams panel=new LayoutParams(0,74,1);
        panel.setMargins(34,0,30,0);
        addView(pointRow,panel);
        String[] names={"목적지 설정","경유지 추가","위치 저장","주변 검색"};
        for(int i=0;i<names.length;i++){
            TextView key=label(pointRow,0,26);
            pointKeys[i]=key;
            key.setGravity(Gravity.CENTER);
            key.setText(names[i]);
            ((LayoutParams)key.getLayoutParams()).setMargins(8,0,8,0);
            GradientDrawable shape=new GradientDrawable();shape.setCornerRadius(10);
            shape.setColor(i==0?0xff107492:0xff2b394a);
            key.setBackground(shape);
            key.setOnClickListener(v->{if(v.getTag() instanceof Integer)MapPointActions.click((android.app.Activity)context,(Integer)v.getTag());});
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
        TextView v = row==placeRow ? new PlaceLabel(getContext()) : row==pointRow ? new PointKey(getContext()) : new TextView(getContext());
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

    private static int pressTint(int foreground){
        return RouteButtonPalette.pressTint(foreground);
    }
    private static final class PointKey extends TextView {
        private final android.graphics.Paint pressPaint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        PointKey(Context context){super(context);}
        @Override protected void drawableStateChanged(){super.drawableStateChanged();invalidate();}
        @Override protected void onDraw(android.graphics.Canvas canvas){
            if(isPressed()&&isEnabled()){
                pressPaint.setColor(pressTint(getCurrentTextColor()));
                canvas.drawRoundRect(new android.graphics.RectF(0,0,getWidth(),getHeight()),10,10,pressPaint);
            }
            super.onDraw(canvas);
        }
    }
    private static final class IconKey extends TextView {
        private final android.graphics.Paint pressPaint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint circlePaint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private boolean hasCircle;
        private int circleColor;
        private android.graphics.drawable.Drawable shortcutIcon;
        private String shortcutTarget="";
        void setShortcutTarget(String target){
            if(target.equals(shortcutTarget))return;
            shortcutTarget=target;shortcutIcon=null;
            if(!target.isEmpty()){
                android.content.ComponentName component=android.content.ComponentName.unflattenFromString(target);
                android.content.pm.PackageManager pm=getContext().getPackageManager();
                try{shortcutIcon=component==null?pm.getApplicationIcon(target):pm.getActivityIcon(component);}
                catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
            }
            invalidate();
        }
        private RouteSymbol image;
        private int symbol=-1;
        IconKey(Context context){super(context);setBackgroundColor(android.graphics.Color.TRANSPARENT);}
        void setCircleColor(int color){hasCircle=true;circleColor=color;invalidate();}
        @Override protected void drawableStateChanged(){super.drawableStateChanged();invalidate();}
        void setSymbol(int type){
            if(type==symbol)return;
            symbol=type;image=new RouteSymbol(type);invalidate();
        }
        @Override protected void onDraw(android.graphics.Canvas canvas){
            float radius=Math.min(34f,Math.min(getWidth(),getHeight())/2f);
            if(hasCircle){
                circlePaint.setColor(circleColor);
                canvas.drawCircle(getWidth()/2f,getHeight()/2f,radius,circlePaint);
            }
            if(isPressed()&&isEnabled()){
                pressPaint.setColor(pressTint(getCurrentTextColor()));
                canvas.drawCircle(getWidth()/2f,getHeight()/2f,radius,pressPaint);
            }
            if(image==null)return;
            int size=Math.min(34,Math.min(getWidth(),getHeight()));
            int left=(getWidth()-size)/2, top=(getHeight()-size)/2;
            // The built-in glyphs follow the active button ink; selected app
            // icons retain their original colors.
            image.setColorFilter(new android.graphics.PorterDuffColorFilter(getCurrentTextColor(),android.graphics.PorterDuff.Mode.SRC_IN));
            android.graphics.drawable.Drawable drawable=shortcutIcon!=null?shortcutIcon:image;
            drawable.setBounds(left,top,left+size,top+size);drawable.draw(canvas);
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
        extra.setShortcutTarget(mode==Placement.RIGHT && symbol==7 && !"Apps".equals(actionName)?actionName:"");
        extra.setContentDescription(actionName);
        extra.setVisibility(mode == Placement.RIGHT ? View.VISIBLE : View.GONE);
        place.requestLayout();place.invalidate();
    }

    void theme(boolean light,boolean fiveW,int custom){
        int barColor=custom!=0?custom:fiveW?(light?0xfff5f2f0:0xff353638):(light?0xff50616d:0xff26343e);
        setBackgroundColor(barColor);pointEdge.color(barColor);
        int ink=custom!=0?RouteButtonPalette.ink(RouteButtonPalette.inset(custom)):fiveW&&light?0xff212b2e:0xfff3f4f1;
        info.setTextColor(ink);place.setTextColor(ink);
        placeIcon.setColorFilter(ink);
        for(int i=0;i<getChildCount();i++){View child=getChildAt(i);if(child instanceof IconKey)((IconKey)child).setTextColor(custom!=0?RouteButtonPalette.ink(custom):ink);}
        int circle=RouteButtonPalette.circle(light,fiveW,custom),circleInk=RouteButtonPalette.ink(circle);
        for(IconKey key:new IconKey[]{cancel,extra}){
            key.setCircleColor(circle);
            key.setTextColor(circleInk);
        }
        for(int i=0;i<pointKeys.length;i++)((GradientDrawable)pointKeys[i].getBackground()).setColor(i==0?0xff107492:(light?0xff394854:0xff2b394a));
        ((GradientDrawable)strip.getBackground()).setColor(custom!=0?AppSlot.inset(custom):fiveW?(light?0xffe1deda:0xff292a2b):(light?0xff394854:0xff1c2934));
    }

    @Override protected void onMeasure(int w,int h){
        int width=MeasureSpec.getSize(w);
        // Match the simulator's strip margin and inner place inset for current location.
        float screen=width/(1f-BottomBarLayout.MEDIA_FRACTION);
        LayoutParams capsule=(LayoutParams)strip.getLayoutParams();
        capsule.setMargins(Math.round(screen*.032f),0,width - Math.round(screen*1401f/1920f),0);
        LayoutParams actionParams=(LayoutParams)pointRow.getLayoutParams();
        actionParams.setMargins(Math.round(screen*.032f),0,Math.round(screen*.021f),0);
        actionParams.height=Math.round(MeasureSpec.getSize(h)*.87f);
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
