package kr.blackr.split.stock;

import android.content.Context;
import android.os.Bundle;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/** Digital frame pictures copied from the split process (Bluelink split_image), kept in the app's files. */
public final class StockFrameStore {
    private StockFrameStore(){}
    static File dir(Context c){File d=new File(c.getFilesDir(),"frame");d.mkdirs();return d;}
    /** "frame": the current list; pictures no longer listed are deleted. */
    public static void list(Context c,Bundle data){
        String[] names=data==null?null:data.getStringArray("names");if(names==null)return;
        HashSet<String> keep=new HashSet<String>();for(String n:names)keep.add(safe(n)+".jpg");
        File[] have=dir(c).listFiles();if(have!=null)for(File f:have)if(!keep.contains(f.getName()))f.delete();
    }
    /** "frame_image": one scaled JPEG. */
    public static void save(Context c,Bundle data){
        String name=data==null?null:data.getString("name");byte[] jpeg=data==null?null:data.getByteArray("jpeg");
        if(name==null||jpeg==null||jpeg.length==0)return;
        File f=new File(dir(c),safe(name)+".jpg"),tmp=new File(dir(c),safe(name)+".tmp");
        try{FileOutputStream o=new FileOutputStream(tmp);try{o.write(jpeg);}finally{o.close();}tmp.renameTo(f);}
        catch(java.io.IOException failure){tmp.delete();}
    }
    static List<File> pictures(Context c){
        File[] f=dir(c).listFiles();List<File> out=new ArrayList<File>();
        if(f!=null){Arrays.sort(f);for(File x:f)if(x.getName().endsWith(".jpg"))out.add(x);}
        return out;
    }
    private static String safe(String n){return n.replaceAll("[^A-Za-z0-9_.-]","_");}
}
