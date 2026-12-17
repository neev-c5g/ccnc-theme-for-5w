package kr.blackr.split.hook;

import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowManager;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Method;

/**
 * With the widget open the stock handle (SS_Button_Window, 80x192) sits at x 1196..1276, 28px short
 * of the card (x 1304). Moving the window afterwards made it jump back and forth whenever the stock
 * app laid it out again (the user, 2026-12-16 car). The position is now changed inside the stock
 * addView/updateViewLayout call itself, so there is only ever one position. Split screen process.
 */
final class OpenGripShift {
    static final int SHIFT=28,OPEN_LEFT=1196,SCREEN=1920,WIDTH=80;
    private static boolean installed;
    private OpenGripShift(){}

    static void install(ModContext mod){
        if(installed)return;
        try{
            Class<?> impl=Class.forName("android.view.WindowManagerImpl");
            MethodHook hook=new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{if(p.args!=null&&p.args.length>=2&&p.args[1] instanceof WindowManager.LayoutParams)adjust((WindowManager.LayoutParams)p.args[1]);}
                    catch(RuntimeException | LinkageError ignored){}
                }
            };
            Method update=impl.getDeclaredMethod("updateViewLayout",android.view.View.class,ViewGroup.LayoutParams.class);
            Method add=impl.getDeclaredMethod("addView",android.view.View.class,ViewGroup.LayoutParams.class);
            Bridge.hookMethod(update,hook);Bridge.hookMethod(add,hook);
            installed=true;
        }catch(Exception | LinkageError failure){
            try{mod.log("open grip shift unavailable: "+failure);}catch(RuntimeException | LinkageError ignored){}
        }
    }
    /** Shifts only the stock open spot; any other position (closed, already shifted) is left alone. */
    static boolean adjust(WindowManager.LayoutParams p){
        CharSequence title=p.getTitle();
        // The car window is wrap_content (dumpsys 2026-12-16 22:19: (1196,0)(wrapxwrap)), not 80 wide.
        if(title==null||!"SS_Button_Window".contentEquals(title)||(p.width!=WIDTH&&p.width!=ViewGroup.LayoutParams.WRAP_CONTENT))return false;
        boolean right=(p.gravity&Gravity.HORIZONTAL_GRAVITY_MASK)==Gravity.RIGHT;
        if(right&&p.x==SCREEN-OPEN_LEFT-WIDTH){p.x-=SHIFT;return true;}
        if(!right&&p.x==OPEN_LEFT){p.x+=SHIFT;return true;}
        return false;
    }
}
