package kr.blackr.split;

import android.content.SharedPreferences;
import splitbar.ThemeModStatusReader;

public final class PanelPalette {
    static final String[] NAMES={"ccNC","5W","유저 커스텀","ccNC 테마와 연동"};
    static String key(boolean light){return light?"palette-light":"palette-dark";}
    static boolean installed(){return ThemeModStatusReader.installed();}
    public static int color(SharedPreferences prefs,boolean light){
        String key=key(light);
        int choice=prefs.getInt(key,0);
        if(choice==3 && installed()){
            int linked=prefs.getInt(light?"lightRgb":"darkRgb",0);
            if(linked!=0)return linked;
            choice=prefs.getBoolean(light?"light5w":"dark5w",false)?1:0;
        }
        if(choice==1)return light?0xfff5f2f0:0xff353638;
        int base=light?0xff45545f:0xff20242b;
        return choice==2?prefs.getInt(key+"-rgb",base):base;
    }
}
