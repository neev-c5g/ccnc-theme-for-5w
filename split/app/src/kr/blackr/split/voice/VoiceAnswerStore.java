package kr.blackr.split.voice;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.SystemClock;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Latest answer card from the stock voice recognition (Kakao i), e.g. "날씨 알려줘" (2026-12-16, the user):
 * the stock screen shows it as a Kakao template; the split widget shows the same information.
 * Lives in the custom split app process (provider and widget service share it).
 */
public final class VoiceAnswerStore {
    public interface Listener { void changed(); }
    public static final class Answer {
        public final String category,title,subtitle,body,provider;public final Bitmap image;public final long at;public final int seq;
        Answer(String c,String t,String s,String b,String p,Bitmap i,long a,int n){category=c;title=t;subtitle=s;body=b;provider=p;image=i;at=a;seq=n;}
    }
    private static final CopyOnWriteArrayList<Listener> listeners=new CopyOnWriteArrayList<Listener>();
    private static Answer latest;private static int seq;
    private VoiceAnswerStore(){}

    static String clean(String value,int max){
        if(value==null)return "";
        String v=value.replace('\n',' ').replace('\r',' ').trim();
        return v.length()>max?v.substring(0,max):v;
    }
    /** From the provider call; returns false when there is nothing to show. */
    public static boolean post(Bundle in){
        if(in==null)return false;
        String title=clean(in.getString("title"),60),subtitle=clean(in.getString("subtitle"),80),body=clean(in.getString("body"),400),
                provider=clean(in.getString("provider"),60),category=clean(in.getString("category"),30);
        Bitmap image=null;byte[] png=in.getByteArray("image");
        if(png!=null && png.length>0 && png.length<=900*1024){
            BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(png,0,png.length,o);
            if(o.outWidth>0 && o.outHeight>0 && o.outWidth<=1200 && o.outHeight<=1200){
                o=new BitmapFactory.Options();o.inPreferredConfig=Bitmap.Config.RGB_565;
                image=BitmapFactory.decodeByteArray(png,0,png.length,o);
            }
        }
        if(title.isEmpty() && subtitle.isEmpty() && body.isEmpty() && image==null)return false;
        synchronized(VoiceAnswerStore.class){
            Answer old=latest;
            if(old!=null && old.title.equals(title) && old.subtitle.equals(subtitle) && old.body.equals(body)
                    && old.image!=null && image==null && SystemClock.elapsedRealtime()-old.at<15000)return true; // keep the picture already shown
            latest=new Answer(category,title,subtitle,body,provider,image,SystemClock.elapsedRealtime(),++seq);
        }
        for(Listener l:listeners)try{l.changed();}catch(RuntimeException ignored){}
        return true;
    }
    public static synchronized Answer latest(){return latest;}
    public static synchronized int seq(){return seq;}
    public static void listen(Listener l){if(l!=null)listeners.addIfAbsent(l);}
    public static void unlisten(Listener l){listeners.remove(l);}
}
