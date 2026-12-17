package kr.blackr.split.hook;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;

/**
 * Voice recognition over the map (the user 2026-12-16): the ccNC bottom bar must not dim, only the map's
 * search button at the top left does, and that shade goes as soon as the screen changes.
 * The theme's bar dims whenever the map window loses focus (BottomMediaView mapFocusListener), and
 * the voice window takes that focus. Its focus listener is wrapped here: a focus loss while voice is up
 * is held back. Navigation process.
 */
final class NaviVoiceFocus {
    static final String BAR_PREFIX="dev.neev.ccnc_media.BottomMediaView";
    /** The map's search button, screen pixels (car capture 2026-12-16). */
    static final int SEARCH_LEFT=4,SEARCH_TOP=2,SEARCH_RIGHT=108,SEARCH_BOTTOM=102;
    private static boolean installed;
    private static volatile boolean voice;
    private static final Handler ui=new Handler(Looper.getMainLooper());
    private static final java.util.Map<ViewTreeObserver.OnWindowFocusChangeListener,Gate> gates=
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<ViewTreeObserver.OnWindowFocusChangeListener,Gate>());
    private static WeakReference<Activity> map=new WeakReference<Activity>(null);
    private static View shade;
    private static ModContext mod;

    private NaviVoiceFocus(){}

    private static boolean floorLogged;
    private static void dumpTree(View v,int depth){
        if(depth>14)return;
        StringBuilder line=new StringBuilder();for(int i=0;i<depth;i++)line.append(' ');
        line.append(v.getClass().getName());
        try{if(v.getId()!=View.NO_ID)line.append(" #").append(v.getResources().getResourceEntryName(v.getId()));}catch(RuntimeException ignored){}
        int[] at=new int[2];v.getLocationOnScreen(at);
        line.append(" @").append(at[0]).append(',').append(at[1]).append(' ').append(v.getWidth()).append('x').append(v.getHeight());
        if(v.getVisibility()!=View.VISIBLE)line.append(" vis=").append(v.getVisibility());
        if(v instanceof android.widget.TextView)line.append(" '").append(((android.widget.TextView)v).getText()).append('\'');
        if(v instanceof android.widget.AdapterView)line.append(" count=").append(((android.widget.AdapterView<?>)v).getCount());
        android.util.Log.i("CustomSplitFloor",line.toString());
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)dumpTree(g.getChildAt(i),depth+1);}
    }
    static void install(ModContext m,LoadedApp app){
        if(installed||app==null||app.context==null)return;
        mod=m;
        try{
            Bridge.hookMethod(ViewTreeObserver.class.getDeclaredMethod("addOnWindowFocusChangeListener",ViewTreeObserver.OnWindowFocusChangeListener.class),new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{
                        Object l=p.args==null||p.args.length!=1?null:p.args[0];
                        if(l==null||l instanceof Gate||!l.getClass().getName().startsWith(BAR_PREFIX))return;
                        ViewTreeObserver.OnWindowFocusChangeListener original=(ViewTreeObserver.OnWindowFocusChangeListener)l;
                        Gate g=gates.get(original);if(g==null){g=new Gate(original);gates.put(original,g);}
                        p.args[0]=g;
                    }catch(RuntimeException | LinkageError ignored){}
                }
            });
            Bridge.hookMethod(ViewTreeObserver.class.getDeclaredMethod("removeOnWindowFocusChangeListener",ViewTreeObserver.OnWindowFocusChangeListener.class),new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{
                        Object l=p.args==null||p.args.length!=1?null:p.args[0];
                        if(l==null||l instanceof Gate)return;
                        Gate g=gates.remove(l);if(g!=null)p.args[0]=g;
                    }catch(RuntimeException | LinkageError ignored){}
                }
            });
            MethodHook resumed=new MethodHook(){@Override protected void afterHookedMethod(Param p){
                if(p.thisObject instanceof Activity)map=new WeakReference<Activity>((Activity)p.thisObject);
            }};
            Bridge.hookMethod(Activity.class.getDeclaredMethod("onResume"),resumed);
            // The theme can attach a new bar in the middle of a voice session (car 1.1.2, w7): it must not go back
            // between the map and the voice window, so it is added without the map's token too.
            try{
                Class<?> wg=Class.forName("android.view.WindowManagerGlobal");
                Bridge.hookMethod(wg.getDeclaredMethod("addView",View.class,ViewGroup.LayoutParams.class,android.view.Display.class,android.view.Window.class),new MethodHook(){
                    @Override protected void beforeHookedMethod(Param p){
                        try{
                            if(!voice || p.args==null || p.args.length!=4 || p.args[3]==null)return;
                            if(!(p.args[1] instanceof android.view.WindowManager.LayoutParams) || !isBar((android.view.WindowManager.LayoutParams)p.args[1]))return;
                            android.view.WindowManager.LayoutParams lp=(android.view.WindowManager.LayoutParams)p.args[1];
                            if(lp.token!=null)return;
                            if(lp.packageName==null && p.args[0] instanceof View)lp.packageName=((View)p.args[0]).getContext().getPackageName();
                            p.args[3]=null;
                            if(barHidden){lp.alpha=0f;lp.flags|=android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;}
                            android.util.Log.i("CustomSplitVoice","new theme bar kept out of the map's windows");
                        }catch(RuntimeException | LinkageError ignored){}
                    }
                });
            }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitVoice","bar add hook unavailable: "+failure);}
            // Parking lot floor list (the user 2026-12-16 20:00, "현재 위치 선택"): record how it is built, once per boot,
            // so it can be redrawn in the split style. Read only.
            Bridge.hookMethod(android.widget.TextView.class.getDeclaredMethod("setText",CharSequence.class,android.widget.TextView.BufferType.class,boolean.class,int.class),new MethodHook(){
                @Override protected void afterHookedMethod(Param p){
                    try{
                        if(floorLogged || p.args==null || !(p.args[0] instanceof CharSequence) || !String.valueOf(p.args[0]).contains("현재 위치 선택"))return;
                        floorLogged=true;final View v=(View)p.thisObject;
                        new Handler(Looper.getMainLooper()).postDelayed(()->{try{View top=v.getRootView();dumpTree(top,0);}catch(RuntimeException ignored){}},800);
                    }catch(RuntimeException | LinkageError ignored){}
                }});
            // Another navigation screen (search, destination) replaces the map: the page changed, no shade.
            Bridge.hookMethod(Activity.class.getDeclaredMethod("onPause"),new MethodHook(){@Override protected void afterHookedMethod(Param p){
                if(p.thisObject==map.get())ui.post(new Runnable(){public void run(){hideShade();}});
            }});
            IntentFilter f=new IntentFilter();
            f.addAction(VoiceSplitGate.START);f.addAction(VoiceSplitGate.BEGIN);f.addAction(VoiceSplitGate.FINISH);
            f.addAction("com.mobis.intent.action.VR_ACTIVITY_BEGIN_TO_NAVI");f.addAction(STOCK_SCENE);
            Context c=app.context.getApplicationContext()!=null?app.context.getApplicationContext():app.context;
            c.registerReceiver(new BroadcastReceiver(){@Override public void onReceive(Context context,Intent intent){
                String a=intent==null?null:intent.getAction();
                if(VoiceSplitGate.START.equals(a)||VoiceSplitGate.BEGIN.equals(a)){if(enabled()){
                    if(!voice){ui.removeCallbacks(unhide);barHidden=false;}
                    voice=true;showShade();
                    restackContext=context;ui.removeCallbacks(restack);ui.removeCallbacks(restackLate);ui.post(restack);ui.postDelayed(restackLate,1300);}}
                else if(VoiceSplitGate.FINISH.equals(a)){voice=false;hideShade();ui.removeCallbacks(restack);ui.removeCallbacks(restackLate);settle();releaseAll();}
                else if(STOCK_SCENE.equals(a)){
                    // The voice app shows one of its own screens (list, "이 장소로 안내할까요?"): no bar over it.
                    if(voice&&enabled()){restackContext=context;barHidden=true;ui.removeCallbacks(restack);ui.post(restack);
                        ui.removeCallbacks(unhide);ui.postDelayed(unhide,60000);}
                }
                else {
                    hideShade();
                    // The voice window often appears 0.5-0.8 s after VR_START (car 22:42:57 "+792ms"), after the
                    // 350 ms re-add: do it again once the voice activity is really up, so its stock screens
                    // (result list, guidance question) are not left under the map.
                    if(voice&&enabled()){restackContext=context;ui.removeCallbacks(restack);ui.postDelayed(restack,250);}
                }
            }},f);
            installed=true;
            android.util.Log.i("CustomSplitVoice","navi voice focus ready");
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitVoice","navi voice focus unavailable: "+failure);}
    }
    // the user 2026-12-17 car layers (1.1.2, w0-w2): the bar window "ccnc_media" is added through the map activity's
    // WindowManager, so it carries the map's app token and sits in the window list right above NaviApp. The voice
    // window above it then restarts the app layer count (21000/21005) and lands under the map (21015/21020): every
    // stock voice screen was invisible, sound only. The old re-add copied the params WITH that token, so the bar
    // went straight back to the same place (dump after "re-added": mToken=AppWindowToken NaviApp). Now the bar is
    // re-added with no token while voice is up: it is then ordered by its own layer, above all apps, and the voice
    // window follows the map directly (21025/21030 as on a stock car).
    static final boolean RESTACK=true;
    static final String STOCK_SCENE="kr.blackr.split.action.VOICE_STOCK_SCENE";
    private static Context restackContext;
    private static View liftedBar;private static android.os.IBinder liftedToken;
    private static boolean barHidden;
    private static Object[] findBar() throws Exception {
        Class<?> g=Class.forName("android.view.WindowManagerGlobal");
        Object global=g.getMethod("getInstance").invoke(null);
        java.lang.reflect.Field fv=g.getDeclaredField("mViews"),fp=g.getDeclaredField("mParams");fv.setAccessible(true);fp.setAccessible(true);
        Object views=fv.get(global),params=fp.get(global);
        synchronized(global){
            java.util.List<?> vl=views instanceof java.util.List?(java.util.List<?>)views:java.util.Arrays.asList((Object[])views);
            java.util.List<?> pl=params instanceof java.util.List?(java.util.List<?>)params:java.util.Arrays.asList((Object[])params);
            for(int i=0;i<vl.size() && i<pl.size();i++){
                Object q=pl.get(i);
                if(q instanceof android.view.WindowManager.LayoutParams && isBar((android.view.WindowManager.LayoutParams)q))return new Object[]{vl.get(i),q};
            }
        }
        return null;
    }
    static boolean isBar(android.view.WindowManager.LayoutParams lp){CharSequence t=lp==null?null:lp.getTitle();return t!=null && "ccnc_media".contentEquals(t);}
    private static android.view.WindowManager plainWm(View bar){
        Context c=bar.getContext().getApplicationContext();if(c==null)c=restackContext;
        return (android.view.WindowManager)c.getSystemService(Context.WINDOW_SERVICE);
    }
    /** Second pass once the voice window is surely up (car: displayed 0.5-0.9 s after VR_START). */
    private static final Runnable restackLate=new Runnable(){public void run(){restack.run();}};
    /** Voice is up: the bar must not sit between the map and the voice window. */
    private static final Runnable restack=new Runnable(){public void run(){
        try{
            if(!RESTACK || !voice)return;
            Object[] found=findBar();if(found==null)return;
            View bar=(View)found[0];android.view.WindowManager.LayoutParams lp=(android.view.WindowManager.LayoutParams)found[1];
            if(lp.token!=null){
                if(!bar.isAttachedToWindow())return;
                android.os.IBinder token=lp.token;android.view.WindowManager wm=plainWm(bar);
                wm.removeViewImmediate(bar);
                lp.token=null;
                try{wm.addView(bar,lp);}
                catch(RuntimeException failure){
                    // Never leave the bar out (the user 2026-12-16 23:0x): back where it was.
                    lp.token=token;
                    try{wm.addView(bar,lp);}catch(RuntimeException again){android.util.Log.w("CustomSplitVoice","theme bar lost: "+again);}
                    android.util.Log.w("CustomSplitVoice","theme bar could not leave the map's windows: "+failure);return;
                }
                liftedBar=bar;liftedToken=token;
                android.util.Log.i("CustomSplitVoice","theme bar moved out of the map's windows for voice");
                undim(bar);
            }else if(liftedBar!=bar){liftedBar=bar;undim(bar);}
            applyHidden(bar,lp);
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitVoice","bar restack failed: "+failure);}
    }};
    /** Stock voice screens have no bar (the user 2026-12-16): the bar window is see-through and passes touches. */
    private static void applyHidden(View bar,android.view.WindowManager.LayoutParams lp){
        boolean hide=voice && barHidden;
        boolean now=lp.alpha==0f;
        if(hide==now)return;
        lp.alpha=hide?0f:1f;
        if(hide)lp.flags|=android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;else lp.flags&=~android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        try{plainWm(bar).updateViewLayout(bar,lp);android.util.Log.i("CustomSplitVoice",hide?"theme bar hidden for the stock voice screen":"theme bar shown again");}
        catch(RuntimeException failure){android.util.Log.w("CustomSplitVoice","theme bar alpha failed: "+failure);}
    }
    private static final Runnable unhide=new Runnable(){public void run(){
        barHidden=false;
        try{Object[] found=findBar();if(found!=null)applyHidden((View)found[0],(android.view.WindowManager.LayoutParams)found[1]);}
        catch(Exception | LinkageError ignored){}
    }};
    /** Voice over: the bar is shown again and goes back into the map's windows, exactly as the theme added it. */
    private static void settle(){
        ui.removeCallbacks(unhide);barHidden=false;
        View lifted=liftedBar;android.os.IBinder token=liftedToken;liftedBar=null;liftedToken=null;
        try{
            Object[] found=findBar();if(found==null)return;
            View bar=(View)found[0];android.view.WindowManager.LayoutParams lp=(android.view.WindowManager.LayoutParams)found[1];
            applyHidden(bar,lp);
            if(lp.token!=null)return;
            if(bar!=lifted || token==null){
                Activity a=map.get();
                token=a==null||a.getWindow()==null?null:a.getWindow().getAttributes().token;
            }
            if(token==null || !bar.isAttachedToWindow())return;
            android.view.WindowManager wm=plainWm(bar);
            wm.removeViewImmediate(bar);
            lp.token=token;
            try{wm.addView(bar,lp);android.util.Log.i("CustomSplitVoice","theme bar back in the map's windows");}
            catch(RuntimeException failure){
                lp.token=null;
                try{wm.addView(bar,lp);}catch(RuntimeException again){android.util.Log.w("CustomSplitVoice","theme bar lost: "+again);}
                android.util.Log.w("CustomSplitVoice","theme bar stays above apps: "+failure);
            }
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitVoice","bar settle failed: "+failure);}
    }
    /** The re-attached bar dims itself because the map has no focus under voice; voice is not a modal. */
    static void undim(final View bar){
        final Runnable clear=new Runnable(){public void run(){if(voice)clearDim(bar);}};
        ui.post(clear);ui.postDelayed(clear,150);ui.postDelayed(clear,600);
    }
    static int clearDim(View v){
        int n=0;
        if(v==null)return 0;
        for(Class<?> c=v.getClass();c!=null && c!=View.class;c=c.getSuperclass()){
            if(!c.getName().startsWith(BAR_PREFIX))continue;
            try{java.lang.reflect.Field f=c.getDeclaredField("modalDimmed");f.setAccessible(true);
                if(f.getBoolean(v)){f.setBoolean(v,false);v.invalidate();}n++;}
            catch(NoSuchFieldException | IllegalAccessException | RuntimeException ignored){}
            break;
        }
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)n+=clearDim(g.getChildAt(i));}
        return n;
    }
    private static boolean enabled(){try{return mod!=null&&mod.enabled();}catch(RuntimeException | LinkageError e){return false;}}

    /** Voice over: tell each held bar the map's real focus. */
    private static void releaseAll(){
        Activity a=map.get();final boolean focused=a==null||a.hasWindowFocus();
        Gate[] all;synchronized(gates){all=gates.values().toArray(new Gate[0]);}
        for(Gate g:all)g.deliver(focused);
    }

    private static void showShade(){
        // The voice window dims the search button itself now (the user 2026-12-16).
        if(true)return;
        Activity a=map.get();
        if(a==null||a.isFinishing()||a.getWindow()==null)return;
        View decor=a.getWindow().getDecorView();
        if(!(decor instanceof ViewGroup))return;
        if(shade!=null&&shade.getParent()==decor){shade.setVisibility(View.VISIBLE);return;}
        hideShade();
        View v=new View(a);
        GradientDrawable d=new GradientDrawable();d.setColor(0x99000000);d.setCornerRadius(18);v.setBackground(d);
        v.setClickable(false);v.setFocusable(false);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(SEARCH_RIGHT-SEARCH_LEFT,SEARCH_BOTTOM-SEARCH_TOP);
        lp.leftMargin=SEARCH_LEFT;lp.topMargin=SEARCH_TOP;lp.gravity=android.view.Gravity.TOP|android.view.Gravity.LEFT;
        try{((ViewGroup)decor).addView(v,lp);shade=v;}catch(RuntimeException ignored){}
    }
    private static void hideShade(){
        View v=shade;shade=null;
        if(v!=null&&v.getParent() instanceof ViewGroup)try{((ViewGroup)v.getParent()).removeView(v);}catch(RuntimeException ignored){}
    }

    static final class Gate implements ViewTreeObserver.OnWindowFocusChangeListener{
        final ViewTreeObserver.OnWindowFocusChangeListener original;
        Gate(ViewTreeObserver.OnWindowFocusChangeListener original){this.original=original;}
        @Override public void onWindowFocusChanged(final boolean focused){
            if(focused){deliver(true);hideShade();return;}
            if(voice)return;
            // The voice window can take focus before VR_START reaches this process: decide a moment later.
            ui.postDelayed(new Runnable(){public void run(){
                Activity a=map.get();
                if(!voice&&(a==null||!a.hasWindowFocus()))deliver(false);
            }},450);
        }
        void deliver(boolean focused){try{original.onWindowFocusChanged(focused);}catch(RuntimeException ignored){}}
    }
}
