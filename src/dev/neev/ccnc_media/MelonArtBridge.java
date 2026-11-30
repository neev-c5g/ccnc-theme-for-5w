package dev.neev.ccnc_media;

import android.content.Intent;
import android.os.Binder;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Forwards only current Melon artwork from the stock split status to navigation. */
final class MelonArtBridge {
 private static final ExecutorService WORKER=Executors.newSingleThreadExecutor();
 private static int hash;private static String title;private static boolean sent;private static long last;
 private MelonArtBridge(){}
 static void install(final ModContext mod,final LoadedApp app){
  try{
   Class<?> status=Class.forName("com.hkmc.splitaidl.MusicStreamingSplitStatus",false,app.classLoader);
   Class<?> owner=Class.forName("com.mobis.splitscreen.right.k.w",false,app.classLoader);
   Method method=owner.getDeclaredMethod("updateMusicStreamingSplitStatus",status);
   if(method.getReturnType()!=Void.TYPE||Modifier.isStatic(method.getModifiers()))return;
   final Field image=status.getDeclaredField("mAlbumArt"),name=status.getDeclaredField("mSongTitle");
   image.setAccessible(true);name.setAccessible(true);method.setAccessible(true);
   Bridge.hookMethod(method,new MethodHook(){protected void beforeHookedMethod(Param p){
    try{
     if(!mod.enabled()||Binder.getCallingUid()!=1000||AndroidRealMode.read(app.classLoader)!=132||p.args==null||p.args.length!=1||!status.isInstance(p.args[0]))return;
     Object a=image.get(p.args[0]),n=name.get(p.args[0]);if(!(a instanceof byte[])||!(n instanceof String))return;
     byte[] raw=(byte[])a;final String song=(String)n;if(raw.length<32||raw.length>524288||song.length()==0||song.length()>256)return;
     int h=Arrays.hashCode(raw);synchronized(MelonArtBridge.class){long now=android.os.SystemClock.elapsedRealtime();if(sent&&h==hash&&song.equals(title)&&now-last<10000L)return;sent=true;hash=h;title=song;last=now;}
     final byte[] data=raw.clone();WORKER.execute(new Runnable(){public void run(){try{
      if(!mod.enabled()||AndroidRealMode.read(app.classLoader)!=132)return;
      Intent intent=new Intent("dev.neev.ccnc_media.GENIE_ART");intent.setPackage("com.mnsoft.navi");intent.putExtra("title",song);intent.putExtra("image",data);intent.putExtra("mode",132);app.context.sendBroadcast(intent);
     }catch(RuntimeException ignored){}catch(LinkageError ignored){}}});
    }catch(Exception ignored){}catch(LinkageError ignored){}
   }});
  }catch(Exception e){mod.log("Melon artwork bridge unavailable");}catch(LinkageError e){mod.log("Melon artwork bridge unavailable");}
 }
}
