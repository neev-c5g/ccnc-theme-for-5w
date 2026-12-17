package kr.blackr.split.media;

import android.os.Binder;
import android.os.Handler;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Same display callback as the theme's Genie/Melon artwork bridge, consumed locally. */
final class StreamingStatusFeed {
    interface Sink {
        void update(String title,String artist,int playing,long position,long duration,byte[] art);
    }
    private volatile long session;
    private volatile int mode = -1;
    void select(int next) {
        if (next!=mode) { session++; mode=next; }
    }
    void install(ClassLoader loader,final Handler ui,final Sink sink) {
        try {
            Class<?> status=Class.forName("com.hkmc.splitaidl.MusicStreamingSplitStatus",false,loader);
            Class<?> owner=Class.forName("com.mobis.splitscreen.right.k.w",false,loader);
            Method callback=owner.getDeclaredMethod("updateMusicStreamingSplitStatus",status);
            final Field song=status.getField("mSongTitle"),artist=status.getField("mArtistName"),
                    timeOnly=status.getField("mIsCurrentTimeUpdate"),playing=status.getField("mIsPlaying"),pos=status.getField("mCurrentTime"),
                    total=status.getField("mTotalTime"),image=status.getField("mAlbumArt");
            callback.setAccessible(true);
            Bridge.hookMethod(callback,new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    final long token=session;
                    if((mode!=131 && mode!=132)||Binder.getCallingUid()!=1000||p.args==null||p.args.length!=1||!status.isInstance(p.args[0]))return;
                    try {
                        Object v=p.args[0]; final String t=(String)song.get(v),a=(String)artist.get(v);
                        final int state=timeOnly.getInt(v)==1?-1:playing.getInt(v); final long elapsed=pos.getLong(v),duration=total.getLong(v);
                        byte[] bytes=(byte[])image.get(v);
                        final byte[] copy=bytes!=null&&bytes.length>0&&bytes.length<=524288?bytes.clone():null;
                        ui.post(new Runnable(){ public void run(){
                            if(token==session) sink.update(t,a,state,elapsed,duration,copy);
                        }});
                    }catch(ReflectiveOperationException|RuntimeException ignored){}
                }
            });
        }catch(ReflectiveOperationException|RuntimeException|LinkageError unavailable){
            android.util.Log.w("CustomSplitMedia","Streaming status unavailable",unavailable);
        }
    }
}
