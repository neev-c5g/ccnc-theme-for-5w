package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

public final class BluetoothNoticeWindowTest {
    static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    static final class Manager implements WindowManager {
        View owned;WindowManager.LayoutParams params;int removals;boolean fail;
        public void addView(View view,ViewGroup.LayoutParams input){if(fail)throw new IllegalStateException();owned=view;params=(WindowManager.LayoutParams)input;}
        public void removeViewImmediate(View view){if(view==owned){owned=null;removals++;}}
    }
    public static void main(String[] args){
        Context context=new Context();Manager manager=new Manager();context.setWindowForTest(manager);
        BluetoothNoticeWindow window=new BluetoothNoticeWindow(context);View root=new View(context),other=new View(context);
        check(window.attach(root),"attach");WindowManager.LayoutParams p=manager.params;
        check(p.type==2046 && p.width==640 && p.height==720 && p.x==1280 && p.y==0,"OSD geometry");
        check(p.gravity==(Gravity.TOP|Gravity.LEFT) && p.format==PixelFormat.TRANSLUCENT,"transparent layout");
        check((p.flags&WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)!=0 && (p.flags&WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)!=0,"no touch or focus interception");
        check(!window.attach(other),"single owner");window.remove(other);check(manager.owned==root,"foreign view preserved");
        window.remove(root);check(manager.owned==null && manager.removals==1,"owned window removed");
        manager.fail=true;check(!window.attach(root) && manager.owned==null,"failure has no owned window");
        check(!new BluetoothNoticeWindow(new Context()).attach(root),"unavailable service falls back");
        System.out.println("BluetoothNoticeWindowTest passed");
    }
}
