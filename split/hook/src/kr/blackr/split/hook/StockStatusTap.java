package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Parcelable;
import android.os.SystemClock;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stock split widget data (weather, calendar, drive mode, EV, seat position, sports) as the
 * car's apps push it into the stock split service (ISplitServiceManager.updateXxxSplitStatus).
 * A copy goes to the custom split app, which draws its own pages (사용자 2026-12-16: "순정위젯 전부
 * … 분할화면 커스텀으로"). Read only: the stock call runs unchanged. Split process.
 */
final class StockStatusTap {
    private static final Uri CONFIG=Uri.parse("content://kr.blackr.customsplit.config");
    /** updateXxxSplitStatus → page kind. Only kinds the custom split draws. */
    static final String[][] KINDS={
        {"updateWeatherSplitStatus","weather"},{"updateCalendarSplitStatus","calendar"},{"updateDriveModeSplitStatus","drive_mode"},
        {"updateEvSplitStatus","ev"},{"updateSeatPositionSplitStatus","seat"},{"updateSportsSplitStatus","sports"}};
    private static boolean installed;
    private static Handler worker;
    private static final Map<String,String> sent=new HashMap<String,String>();
    private static final Map<String,Long> sentAt=new HashMap<String,Long>();
    private static final java.util.Set<String> logged=new java.util.HashSet<String>();

    static boolean install(ClassLoader loader,final Context context){
        if(installed || loader==null || context==null)return installed;
        try{
            Class<?> service=Class.forName(ConnectedOsdHook.SERVICE,false,loader);
            int hooked=0;
            for(final String[] k:KINDS){
                Method target=null;
                for(Method m:service.getDeclaredMethods())
                    if(m.getName().equals(k[0]) && m.getParameterTypes().length==1 && Parcelable.class.isAssignableFrom(m.getParameterTypes()[0])){target=m;break;}
                if(target==null)continue;
                Bridge.hookMethod(target,new MethodHook(){@Override protected void afterHookedMethod(Param p){
                    try{if(p.args!=null && p.args.length==1 && p.args[0]!=null)capture(context,k[1],p.args[0]);}
                    catch(RuntimeException | LinkageError | OutOfMemoryError ignored){}
                }});
                hooked++;
            }
            installed=hooked>0;
            android.util.Log.i("CustomSplitStock","stock status hooks="+hooked);
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitStock","stock status unavailable: "+failure);}
        return installed;
    }

    private static synchronized void capture(final Context context,final String kind,Object status){
        StringBuilder signature=new StringBuilder();
        final Bundle data=toBundle(status,0,signature);
        String sig=signature.toString();
        long now=SystemClock.elapsedRealtime();Long last=sentAt.get(kind);
        // Field names are still being matched to real car data (2026-12-16): every change is logged in full.
        boolean first=logged.add(kind);
        if(first||!sig.equals(sent.get(kind))){
            String head=(first?"first ":"data ")+kind+": ";
            for(int i=0,n=0;i<sig.length()&&n<12;i+=900,n++)android.util.Log.i("CustomSplitStock",head+"["+n+"] "+sig.substring(i,Math.min(sig.length(),i+900)));
        }
        if(sig.equals(sent.get(kind)) && last!=null && now-last<60000)return;
        sent.put(kind,sig);sentAt.put(kind,now);
        if(worker==null){HandlerThread t=new HandlerThread("customsplit-stock-status");t.start();worker=new Handler(t.getLooper());}
        worker.post(new Runnable(){public void run(){
            try{Bundle b=new Bundle();b.putString("kind",kind);b.putBundle("data",data);context.getContentResolver().call(CONFIG,"stock_status",null,b);}
            catch(RuntimeException failure){android.util.Log.w("CustomSplitStock","send "+kind+" failed: "+failure);}
        }});
    }

    /** Fields of a stock status object as a Bundle (strings, numbers, lists, nested objects, small pictures). */
    static Bundle toBundle(Object o,int depth,StringBuilder sig){
        Bundle b=new Bundle();
        if(o==null || depth>4)return b;
        for(Class<?> c=o.getClass();c!=null && c!=Object.class;c=c.getSuperclass()){
            for(Field f:c.getDeclaredFields()){
                if(Modifier.isStatic(f.getModifiers()) || f.isSynthetic())continue;
                String name=f.getName();if(b.containsKey(name))continue;
                Object v;
                try{f.setAccessible(true);v=f.get(o);}catch(Exception e){continue;}
                put(b,name,v,depth,sig);
            }
        }
        return b;
    }
    private static void put(Bundle b,String name,Object v,int depth,StringBuilder sig){
        if(v==null)return;
        if(v instanceof String){b.putString(name,(String)v);sig.append(name).append('=').append(v).append(';');}
        else if(v instanceof Integer){b.putInt(name,(Integer)v);sig.append(name).append('=').append(v).append(';');}
        else if(v instanceof Long){b.putLong(name,(Long)v);sig.append(name).append('=').append(v).append(';');}
        else if(v instanceof Double){b.putDouble(name,(Double)v);sig.append(name).append('=').append(v).append(';');}
        else if(v instanceof Float){b.putDouble(name,((Float)v).doubleValue());sig.append(name).append('=').append(v).append(';');}
        else if(v instanceof Boolean){b.putBoolean(name,(Boolean)v);sig.append(name).append('=').append(v).append(';');}
        else if(v instanceof int[]){b.putIntArray(name,(int[])v);sig.append(name).append('=').append(java.util.Arrays.toString((int[])v)).append(';');}
        else if(v instanceof java.util.Date){b.putLong(name,((java.util.Date)v).getTime());sig.append(name).append('=').append(((java.util.Date)v).getTime()).append(';');}
        else if(v instanceof Bitmap){
            Bitmap bmp=(Bitmap)v;
            if(!bmp.isRecycled() && bmp.getWidth()>0 && bmp.getHeight()>0){
                int w=bmp.getWidth(),h=bmp.getHeight(),s=Math.max(w,h);
                b.putParcelable(name,s>96?Bitmap.createScaledBitmap(bmp,Math.max(1,w*96/s),Math.max(1,h*96/s),true):bmp);
                sig.append(name).append("=bmp").append(w).append('x').append(h).append(';');
            }
        }
        else if(v instanceof List){
            if(depth>=4)return;
            ArrayList<Bundle> items=new ArrayList<Bundle>();
            sig.append(name).append("=[");
            int n=0;for(Object item:(List<?>)v){if(n++>=12)break;
                if(item instanceof String){Bundle s=new Bundle();s.putString("value",(String)item);items.add(s);sig.append(item).append(',');}
                else items.add(toBundle(item,depth+1,sig));}
            sig.append("];");
            b.putParcelableArrayList(name,items);
        }
        else if(depth<4 && !(v instanceof Context) && v.getClass().getName().startsWith("com.hkmc.")){
            sig.append(name).append("={");b.putBundle(name,toBundle(v,depth+1,sig));sig.append("};");
        }
    }
}
