package dev.neev.ccnc_media;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

/** App-owned map controls, placed only over the original home and menu cells. */
final class StockMapButtons {
    private final Activity activity;
    private FrameLayout parent;
    private Key search;
    private View menuTouch;
    private static java.lang.ref.WeakReference<StockMapButtons> current;
    private static boolean observerInstalled;
    private static volatile boolean popupShowing;
    static boolean popupShowing(){return popupShowing;}
    private static synchronized void observePopups(ClassLoader loader){
        if(observerInstalled)return;
        try{
            Class<?> api=Class.forName("com.mnsoft.navi.NativeCall",false,loader);
            for(java.lang.reflect.Method method:api.getDeclaredMethods()){
                Class<?>[] types=method.getParameterTypes();
                boolean legacy=method.getName().equals("controlSplitScreenStatus") && types.length==2;
                boolean modern=method.getName().equals("controlSplitScreenStatusNew") && types.length==3 && types[2]==boolean.class;
                if(!(legacy||modern) || types[0]!=int.class || types[1]!=boolean.class)continue;
                hmgapi.hook.Bridge.hookMethod(method,new hmgapi.hook.MethodHook(){
                    @Override protected void afterHookedMethod(Param p){
                        if(p.hasThrowable() || !Integer.valueOf(3).equals(p.args[0]))return;
                        popupShowing=Boolean.TRUE.equals(p.args[1]);
                        new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{
                            StockMapButtons controls=current==null?null:current.get();
                            if(controls!=null && controls.search!=null)controls.search.invalidate();
                            WarmerBar.invalidateTracked();
                        });
                    }
                });
                observerInstalled=true;
            }
        }catch(ReflectiveOperationException | LinkageError | RuntimeException unavailable){
            android.util.Log.w("CcncMapButtons","Stock popup observer unavailable",unavailable);
        }
    }
    static boolean menuIsOpen(Activity a){
        StockMapButtons b=current==null?null:current.get();
        return b!=null && b.activity==a && b.menuTouch!=null;
    }
    static void menu(Activity a,boolean open){
        StockMapButtons b=current==null?null:current.get();
        if(b!=null && b.activity==a)b.setMenu(open);
    }
    private void setMenu(boolean open){
        if(parent==null||search==null)return;
        if(menuTouch!=null){parent.removeView(menuTouch);menuTouch=null;}
        search.setVisibility(open?View.GONE:View.VISIBLE);
        if(open){
            menuTouch=new View(activity){
                @Override public boolean onTouchEvent(MotionEvent e){
                    if(e.getActionMasked()==MotionEvent.ACTION_DOWN)post(()->setMenu(false));
                    return false;
                }
            };
            parent.addView(menuTouch,new FrameLayout.LayoutParams(-1,-1));
        }
    }

    StockMapButtons(Activity activity) { this.activity = activity; }

    void update(boolean enabled) {
        View content = activity.findViewById(android.R.id.content);
        if (!enabled || !(content instanceof FrameLayout) || content.getHeight() != 720 ||
                (content.getWidth() != 1280 && content.getWidth() != 1920)) {
            remove();
            return;
        }
        if (parent == content) return;
        remove();
        parent = (FrameLayout) content;
        observePopups(activity.getClassLoader());
        current=new java.lang.ref.WeakReference<>(this);
        search = add("통합검색", 8, 6, 96, 92, () -> activity.sendBroadcast(
                new Intent("com.hkmc.intent.action.ACTION_NAVI_TOTALSEARCH")
                        .setPackage("com.mnsoft.navi").addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY)));
    }

    private Key add(String name, int x, int y, int width, int height, Runnable action) {
        Key key = new Key(name);
        key.setContentDescription(name);
        key.setOnClickListener(v -> {
            if (activity.hasWindowFocus() && !activity.isFinishing()) {
                try { action.run(); }
                catch (RuntimeException e) { android.util.Log.w("CcncMapButtons", name, e); }
            }
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(width,height,Gravity.TOP|Gravity.LEFT);
        lp.leftMargin=x; lp.topMargin=y;
        parent.addView(key, lp);
        return key;
    }

    void remove() {
        if (parent == null) return;
        setMenu(false);
        parent.removeView(search);
        parent=null;
    }

    private final class Key extends View {
        final String name;
        final RouteSymbol dark=new RouteSymbol(11),lightIcon=new RouteSymbol(12);
        final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        Key(String name) { super(activity); this.name=name; }
        @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);invalidate();}
        @Override protected void onDraw(Canvas c) {
            boolean light = ThemeMode.isLight(getResources().getConfiguration().uiMode);
            float cx=getWidth()/2f, cy=getHeight()/2f;
            pen.setColor(light?0xffe7e9ea:0xff303941); pen.setStyle(Paint.Style.FILL);
            float radius="통합검색".equals(name)?19:0;
            c.drawRoundRect(new android.graphics.RectF(0,0,getWidth(),getHeight()),radius,radius,pen);
            int left=Math.round(cx)-26,top=Math.round(cy)-26;
            RouteSymbol symbol=light?lightIcon:dark;
            symbol.setBounds(left,top,left+50,top+50);
            symbol.draw(c);
            // A focus-taking dialog already dims the activity window through WindowManager.
            // The stock non-focusable popup still needs an explicit tint on this in-window key.
            if(popupShowing && activity.hasWindowFocus()){
                pen.setColor(0x99000000);
                c.drawRoundRect(new android.graphics.RectF(0,0,getWidth(),getHeight()),radius,radius,pen);
            }
        }
    }
}
