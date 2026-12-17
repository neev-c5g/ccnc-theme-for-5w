package dev.neev.ccnc_media;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;


import java.lang.ref.WeakReference;
import java.util.List;

/** Retains only the visible map bar while the stock seat popup owns the foreground. */
final class WarmerBar {
    static final String PACKAGE="com.hkmc.telematics.service.apps.climate";
    private static WeakReference<BottomMediaView> bar=new WeakReference<>(null);
    private static BitmapDrawable snapshot;
    private static View snapshotHost;
    private static BottomMediaView original;
    private static float originalAlpha;
    static boolean isShowing(){return snapshot!=null;}
    static void invalidateTracked(){BottomMediaView view=bar.get();if(view!=null)view.invalidate();}
    static void track(BottomMediaView v){bar=new WeakReference<>(v);}
    static void untrack(BottomMediaView v){if(bar.get()==v){clear();bar.clear();}}
    static ComponentName top(Activity a){
        try{
            ActivityManager am=(ActivityManager)a.getSystemService(Context.ACTIVITY_SERVICE);
            List<ActivityManager.RunningTaskInfo> tasks=am.getRunningTasks(1);
            return tasks.isEmpty()?null:tasks.get(0).topActivity;
        }catch(RuntimeException unavailable){return null;}
    }
    static boolean warmer(ComponentName n){return n!=null && PACKAGE.equals(n.getPackageName()) && (PACKAGE+".activities.SeatHeatVentPopup").equals(n.getClassName());}
    static boolean visible(Activity a){
        BottomMediaView v=bar.get();
        return v!=null && v.getContext()==a && v.isShown() && v.getHeight()==85 && (v.getWidth()==1920||v.getWidth()==1280);
    }
    static boolean show(Activity a){
        if(snapshot!=null)return true;
        if(!visible(a))return false;
        BottomMediaView v=bar.get();
        int[] pos=new int[2];v.getLocationOnScreen(pos);
        if(pos[0]!=0||pos[1]!=635)return false;
        try{
            Bitmap b=Bitmap.createBitmap(v.getWidth(),85,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(b);v.draw(canvas);
            if(!v.isModalDimmed())canvas.drawColor(0x99000000);
            // Draw in the map activity's window so the foreground climate popup always wins.
            View decor=a.getWindow().getDecorView();
            int[] origin=new int[2];decor.getLocationOnScreen(origin);
            BitmapDrawable image=new BitmapDrawable(a.getResources(),b);
            int left=pos[0]-origin[0], top=pos[1]-origin[1];
            image.setBounds(left,top,left+v.getWidth(),top+v.getHeight());
            decor.getOverlay().add(image);
            snapshotHost=decor;snapshot=image;original=v;originalAlpha=v.getAlpha();
            v.setWarmerInput(true);v.setAlpha(0f);
            return true;
        }catch(RuntimeException unavailable){clear();return false;}
    }
    static void clear(){
        if(snapshotHost!=null && snapshot!=null)snapshotHost.getOverlay().remove(snapshot);
        snapshotHost=null;snapshot=null;
        if(original!=null){
            original.setAlpha(originalAlpha);
            original.setWarmerInput(false);
            original=null;
        }
    }
}
