package kr.blackr.split.media;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Binder;
import android.os.Handler;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;

/** Same channel-art file and square station-logo lookup as the theme's RadioArtBridge. */
final class StationArtworkFeed {
    interface Sink { void show(int mode,String title,String artist,int play,byte[] image); }
    private final Context context;
    private final Handler ui,worker;
    private final Sink sink;
    private volatile int mode=-1;
    private volatile long session;
    private long revision;
    private String lastImageKey;
    StationArtworkFeed(Context context,Handler ui,Handler worker,Sink sink){
        this.context=context;this.ui=ui;this.worker=worker;this.sink=sink;
        install(true);install(false);
    }
    void select(int next){
        if(mode!=next){session++;mode=next;revision++;lastImageKey=null;}
    }
    void requestStationLogo(final int source,final String title,final String artist){
        if(mode!=source || artist==null || title==null)return;
        final String key=title+"|"+artist+"|";
        if(lastImageKey!=null && lastImageKey.startsWith(key))return;
        lastImageKey=key;
        final long request=++revision;
        worker.post(new Runnable(){public void run(){
            final byte[] bytes=load(null,artist);
            ui.post(new Runnable(){public void run(){
                if(mode!=source||request!=revision)return;
                if(bytes!=null)sink.show(source,title,artist,-1,bytes);
                else lastImageKey=null;
            }});
        }});
    }
    void requestNature(final String title,final String name){
        if(mode!=129 || name==null || !name.matches("[a-z0-9_]{1,48}"))return;
        String key=title+"|nature|"+name;
        if(key.equals(lastImageKey))return;
        lastImageKey=key;
        final long request=++revision;
        worker.post(new Runnable(){public void run(){
            byte[] image=null;
            Bitmap bitmap=null;
            try{
                String pkg="com.hkmc.av.app.naturesound";
                android.content.res.Resources resources=context.getPackageManager().getResourcesForApplication(pkg);
                int id=resources.getIdentifier("sound_bg_"+name,"drawable",pkg);
                if(id!=0){
                    BitmapFactory.Options opt=new BitmapFactory.Options();
                    opt.inJustDecodeBounds=true;BitmapFactory.decodeResource(resources,id,opt);
                    opt.inJustDecodeBounds=false;opt.inSampleSize=1;
                    while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>640)opt.inSampleSize*=2;
                    bitmap=BitmapFactory.decodeResource(resources,id,opt);
                    if(bitmap!=null){
                        ByteArrayOutputStream out=new ByteArrayOutputStream();
                        if(bitmap.compress(Bitmap.CompressFormat.JPEG,90,out)&&out.size()<=524288)image=out.toByteArray();
                    }
                }
            }catch(Exception ignored){}finally{if(bitmap!=null)bitmap.recycle();}
            final byte[] bytes=image;
            ui.post(new Runnable(){public void run(){
                if(mode!=129||request!=revision)return;
                if(bytes!=null)sink.show(129,title,null,-1,bytes);
                else lastImageKey=null;
            }});
        }});
    }
    private void install(final boolean radio){
        try {
            ClassLoader loader=context.getClassLoader();
            String kind=radio?"Radio":"NatureSound";
            Class<?> status=Class.forName("com.hkmc.splitaidl."+kind+"SplitStatus",false,loader);
            Class<?> owner=Class.forName("com.mobis.splitscreen.right.k.w",false,loader);
            Method callback=owner.getDeclaredMethod("update"+kind+"SplitStatus",status);
            final Field label=status.getField(radio?"mChannelName":"mSongTitle");
            final Field image=status.getField(radio?"mChannelArt":"mSsImage");
            final Field frequency=radio?status.getField("mCurrentFrequency"):null;
            final Field playing=radio?null:status.getField("mIsPlaying");
            Bridge.hookMethod(callback,new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    final long token=session;
                    final int source=mode;
                    if(Binder.getCallingUid()!=1000 || (radio?source!=2&&source!=3&&source!=4:source!=129)
                            ||p.args==null||p.args.length!=1||p.args[0]==null)return;
                    try{
                        Object value=p.args[0];
                        String name=(String)label.get(value);
                        final String artist=radio?name:null;
                        final String path=(String)image.get(value);
                        float f=radio?frequency.getFloat(value):0;
                        if(radio&&(f<=0||Float.isNaN(f)||Float.isInfinite(f)))return;
                        final String title=radio?(source==4?"AM ":"FM ")+String.format(Locale.US,"%.1f",f):name;
                        final int play=radio?-1:playing.getInt(value);
                        ui.post(new Runnable(){public void run(){
                            if(token!=session)return;
                            sink.show(source,title,artist,play,null);
                            if(!radio){requestNature(title,path);return;}
                            String key=title+"|"+artist+"|"+path;
                            if(key.equals(lastImageKey))return;
                            lastImageKey=key;
                            final long request=++revision;
                            worker.post(new Runnable(){public void run(){
                                if(token!=session)return;
                                final byte[] data=load(path,artist);
                                ui.post(new Runnable(){public void run(){
                                    if(token!=session||request!=revision)return;
                                    if(data!=null)sink.show(source,title,artist,-1,data);
                                    else lastImageKey=null;
                                }});
                            }});
                        }});
                    }catch(ReflectiveOperationException|RuntimeException ignored){}
                }
            });
        }catch(ReflectiveOperationException|RuntimeException|LinkageError e){
            android.util.Log.w("CustomSplitMedia","Stock artwork callback unavailable",e);
        }
    }
    private byte[] load(String path,String station){
        Bitmap bitmap=null;
        try{
            if(path!=null && path.startsWith("/") && path.length()<=1024){
                java.io.File file=new java.io.File(path).getCanonicalFile();
                if(file.isFile() && file.length()>0 && file.length()<=524288){
                    BitmapFactory.Options o=new BitmapFactory.Options();
                    o.inJustDecodeBounds=true;BitmapFactory.decodeFile(file.getPath(),o);
                    if(o.outWidth>0 && o.outHeight>0 && o.outWidth<=4096 && o.outHeight<=4096){
                        o.inJustDecodeBounds=false;o.inSampleSize=1;
                        while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>512)o.inSampleSize*=2;
                        bitmap=BitmapFactory.decodeFile(file.getPath(),o);
                    }
                }
            }
            if(bitmap==null && station!=null && !station.isEmpty()){
                String key=station.split("\\[",2)[0].trim();
                Class<?> catalog=Class.forName("com.mobis.splitscreen.right.i.l",false,context.getClassLoader());
                int id=(Integer)catalog.getMethod("o",String.class).invoke(catalog.getMethod("dP").invoke(null),key);
                if(id!=0)bitmap=BitmapFactory.decodeResource(context.getResources(),id);
            }
            if(bitmap==null)return null;
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            return bitmap.compress(Bitmap.CompressFormat.PNG,100,out)&&out.size()<=524288?out.toByteArray():null;
        }catch(Exception|LinkageError e){return null;}
        finally{if(bitmap!=null)bitmap.recycle();}
    }
}
