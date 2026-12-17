package kr.blackr.split.hook;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Parcel;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.Arrays;

/**
 * Data for two more stock-like pages that the stock split app reads itself rather than receiving
 * (the user 2026-12-16 "충전소, 디지털 액자 가져와"). Split process (system uid), which may read both:
 * - EV stations: the navi service (com.mnsoft.navi.InterfaceService, transaction 28, type 1 =
 *   AIDL_COMMON_GET_EV_JSONDATA) returns the near / favourite / on-route station JSON the stock page shows.
 * - Digital frame: the Bluelink pictures the theme settings app stores for the split screen,
 *   /oem_data/wallpaper/User_N/split_image (system only, mode 600), scaled down and copied to the app.
 */
final class StockExtraFeed {
    private static final Uri CONFIG=Uri.parse("content://kr.blackr.customsplit.config");
    private static final long STATION_EVERY=15000,FRAME_EVERY=60000;
    private static Handler worker;
    private static Context context;
    private static volatile IBinder navi;
    private static boolean bindTried;
    private static String sentStations;
    private static String sentFrames="";
    private StockExtraFeed(){}

    static void start(Context c){
        if(worker!=null||c==null)return;
        context=c;
        HandlerThread t=new HandlerThread("customsplit-stock-extra");t.start();worker=new Handler(t.getLooper());
        worker.postDelayed(stations,4000);
        worker.postDelayed(frames,6000);
        worker.postDelayed(power,5000);
    }

    /**
     * Car 2026-12-16 22:53: our own bind never connected (no station ever sent), while the stock split's navi
     * proxy (com.b.a.a) answers transaction 28 at once. Borrow that proxy's binder whenever the stock uses it.
     */
    private static ClassLoader stockLoader;
    private static String sentPower;
    /**
     * "전력 소비량" as the stock page computes it (w/f.fW, car 2026-12-16 22:54): HEVManager.getHEVStatus flags,
     * kW. Motor = (69 + 70) / 10 (1023 = invalid), climate = 79 * 2 / 100, electronics = 36 / 100,
     * battery care = (51 * 2 + 67 * 10) / 100. Climate and electronics matched the stock log; motor and battery
     * read 0 parked and still need a drive to confirm.
     */
    private static final Runnable power=new Runnable(){public void run(){
        worker.removeCallbacks(this);
        try{
            Object hev=Class.forName("com.mobis.splitscreen.right.n.j",false,stockLoader).getMethod("gK").invoke(null);
            if(hev!=null){
                java.lang.reflect.Method st=hev.getClass().getMethod("getHEVStatus",int.class);
                int m1=(Integer)st.invoke(hev,69),m2=(Integer)st.invoke(hev,70);
                double motor=((m1>1023?0:m1)+(m2>1023?0:m2))/10.0;
                double climate=(Integer)st.invoke(hev,79)*2/100.0;
                double other=(Integer)st.invoke(hev,36)/100.0;
                double battery=((Integer)st.invoke(hev,51)*2+(Integer)st.invoke(hev,67)*10)/100.0;
                String sig=motor+"|"+climate+"|"+other+"|"+battery;
                if(!sig.equals(sentPower)){
                    Bundle b=new Bundle();b.putDouble("motor",motor);b.putDouble("climate",climate);b.putDouble("other",other);b.putDouble("battery",battery);
                    if(send("power",b)){sentPower=sig;log("power sent");}
                }
            }
        }catch(Exception | LinkageError failure){log("power failed: "+failure);}
        worker.postDelayed(this,2000);
    }};
    static void borrowStockNavi(ClassLoader loader){
        stockLoader=loader;
        try{
            Class<?> proxy=Class.forName("com.b.a.a",false,loader);
            hmgapi.hook.MethodHook grab=new hmgapi.hook.MethodHook(){@Override protected void afterHookedMethod(Param p){
                try{if(p.thisObject instanceof android.os.IInterface){IBinder b=((android.os.IInterface)p.thisObject).asBinder();
                    if(b!=null&&b!=navi){navi=b;log("stations: using the stock navi connection");if(worker!=null)worker.post(stations);}}}
                catch(RuntimeException | LinkageError ignored){}
            }};
            // Never asBinder itself: the grab calls asBinder, and hooking it recursed until the split
            // process overflowed its stack (car 2026-12-16 23:11:39, 1.0.35-1.0.38).
            for(java.lang.reflect.Method m:proxy.getDeclaredMethods())
                if(!java.lang.reflect.Modifier.isAbstract(m.getModifiers()) && !"asBinder".equals(m.getName()) && m.getReturnType()==String[].class)
                    hmgapi.hook.Bridge.hookMethod(m,grab);
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitStock","stock navi proxy unavailable: "+failure);}
    }
    private static void bindNavi(){
        try{
            Intent i=new Intent("com.mnsoft.navi.InterfaceService");i.setPackage("com.mnsoft.navi");
            boolean ok=context.bindService(i,new ServiceConnection(){
                public void onServiceConnected(ComponentName n,IBinder b){navi=b;worker.post(stations);}
                public void onServiceDisconnected(ComponentName n){navi=null;}
            },Context.BIND_AUTO_CREATE);
            log("stations: own navi bind="+ok);
        }catch(RuntimeException failure){android.util.Log.w("CustomSplitStock","navi bind failed: "+failure);}
    }

    private static final Runnable stations=new Runnable(){public void run(){
        worker.removeCallbacks(this);
        try{
            IBinder b=navi;
            if(b==null||!b.isBinderAlive()){navi=null;if(!bindTried){bindTried=true;bindNavi();}}
            else{
                Parcel in=Parcel.obtain(),out=Parcel.obtain();
                try{
                    in.writeInterfaceToken("com.mnsoft.navi.IInterfaceService");in.writeInt(1);in.writeDoubleArray(null);in.writeStringArray(null);
                    b.transact(28,in,out,0);out.readException();
                    String[] r=out.createStringArray();
                    String json=r!=null&&r.length>0?r[0]:null;
                    if(json==null)log("stations: navi returned none");
                    else if(!json.equals(sentStations)){
                        Bundle data=new Bundle();data.putString("json",json);
                        // Marked sent only once the app took it: the first calls after boot can come before the app is up.
                        if(send("ev_station",data)){sentStations=json;log("stations sent length="+json.length());}
                    }
                }finally{in.recycle();out.recycle();}
            }
        }catch(Exception failure){android.util.Log.w("CustomSplitStock","stations failed: "+failure);}
        worker.postDelayed(this,STATION_EVERY);
    }};

    /** The newest User_N/split_image folder that has pictures. */
    private static File frameDir(){
        File root=new File("/oem_data/wallpaper");File best=null;
        File[] users=root.listFiles();if(users==null)return null;
        for(File u:users){File d=new File(u,"split_image");String[] n=d.list();if(n!=null&&n.length>0&&(best==null||d.lastModified()>best.lastModified()))best=d;}
        return best;
    }
    private static final Runnable frames=new Runnable(){public void run(){
        worker.removeCallbacks(this);
        try{
            File dir=frameDir();
            String[] names=dir==null?new String[0]:dir.list();if(names==null)names=new String[0];
            Arrays.sort(names);
            String list=dir==null?"":dir.getPath()+"|"+join(names);
            log("frame folder="+(dir==null?"none":dir.getPath())+" pictures="+names.length);
            if(!list.equals(sentFrames)){
                boolean ok=true;
                for(int i=0;i<names.length&&ok;i++){
                    byte[] jpeg=scaled(new File(dir,names[i]));if(jpeg==null)continue;
                    Bundle img=new Bundle();img.putString("name",names[i]);img.putByteArray("jpeg",jpeg);
                    ok=send("frame_image",img);
                }
                // The list goes last: the app drops pictures no longer listed and redraws the page.
                Bundle head=new Bundle();head.putStringArray("names",names);
                if(ok&&send("frame",head))sentFrames=list;
                android.util.Log.i("CustomSplitStock","frame pictures sent="+names.length);
            }
        }catch(Exception | OutOfMemoryError failure){android.util.Log.w("CustomSplitStock","frame failed: "+failure);}
        worker.postDelayed(this,list().equals(sentFrames)?FRAME_EVERY:10000);
    }};
    private static String join(String[] a){StringBuilder b=new StringBuilder();for(String s:a)b.append(s).append(',');return b.toString();}
    /** At most 720 px on the long side, JPEG 85: about 60–120 KB, well under one binder call. */
    private static byte[] scaled(File f){
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getPath(),o);
        if(o.outWidth<=0||o.outHeight<=0)return null;
        int sample=1;while(Math.max(o.outWidth,o.outHeight)/(sample*2)>=720)sample*=2;
        BitmapFactory.Options d=new BitmapFactory.Options();d.inSampleSize=sample;
        Bitmap b=BitmapFactory.decodeFile(f.getPath(),d);if(b==null)return null;
        int w=b.getWidth(),h=b.getHeight(),s=Math.max(w,h);
        if(s>720){Bitmap r=Bitmap.createScaledBitmap(b,w*720/s,h*720/s,true);if(r!=b)b.recycle();b=r;}
        ByteArrayOutputStream out=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.JPEG,85,out);b.recycle();
        return out.toByteArray();
    }
    private static boolean send(String kind,Bundle data){
        try{Bundle b=new Bundle();b.putString("kind",kind);b.putBundle("data",data);return context.getContentResolver().call(CONFIG,"stock_status",null,b)!=null;}
        catch(RuntimeException failure){android.util.Log.w("CustomSplitStock","send "+kind+" failed: "+failure);return false;}
    }
    private static final java.util.Set<String> said=new java.util.HashSet<String>();
    private static void log(String line){if(said.add(line))android.util.Log.i("CustomSplitStock",line);}
    private static String list(){File d=frameDir();String[] n=d==null?null:d.list();if(n==null)return "";Arrays.sort(n);return d.getPath()+"|"+join(n);}
}
