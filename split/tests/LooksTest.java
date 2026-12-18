package kr.blackr.split;
import android.content.SharedPreferences;
public final class LooksTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static void set(SharedPreferences p,String el,String v){Looks.store(p,p.edit(),el,v,0,false);}
    static void set(SharedPreferences p,String el,String v,int rgb){Looks.store(p,p.edit(),el,v,rgb,true);}
    public static void main(String[] a){
        SharedPreferences p=new SharedPreferences();
        // An existing install: ccNC widget, Pleos drawer, nothing stored as a look yet.
        p.edit().putString("ui-style","ccnc").putString("voice-style","ccnc").putString("drawer-style","pleos");
        check("ccnc".equals(Looks.get(p,"split")),"widget look read from ui-style");
        check("ccnc".equals(Looks.get(p,"notice")),"notices followed the widget style before");
        check("pleos".equals(Looks.get(p,"drawer")),"drawer look read from drawer-style");
        check(Looks.tint(p,"notice",true)==0 && Looks.tint(p,"drawer",false)==0,"ccNC and Pleos keep their own colours");
        // 5W on notices: ccNC shape, 5W colours per mode.
        set(p,"notice","5w");
        check("ccnc".equals(p.getString("notice-style",null)),"5W keeps the ccNC shape");
        check(Looks.tint(p,"notice",true)==0xfff5f2f0 && Looks.tint(p,"notice",false)==0xff353638,"5W tint per mode");
        check("ccnc".equals(p.getString("ui-style",null)),"another element is not rewritten");
        // Custom colour on the drawer.
        set(p,"notice","custom",0x112233);
        check("ccnc".equals(p.getString("notice-style",null)),"custom keeps the ccNC shape");
        check(Looks.tint(p,"notice",true)==0xff112233 && Looks.tint(p,"notice",false)==0xff112233,"custom tint is opaque");
        set(p,"notice","5w");
        // Widget: 5W and custom go to the widget palette, linked to index 3.
        set(p,"split","5w");check(p.getInt("palette-light",-1)==1 && p.getInt("palette-dark",-1)==1,"widget 5W palette");
        set(p,"split","custom",0x445566);check(p.getInt("palette-light",-1)==2 && p.getInt("palette-dark-rgb",0)==0xff445566,"widget custom palette");
        set(p,"split","linked");check(p.getInt("palette-light",-1)==3 && "linked".equals(Looks.get(p,"split")),"widget linked palette");
        // Linked follows the bar, also when the bar changes later.
        set(p,"notice","linked");
        check(Looks.tint(p,"notice",true)==0xff50616d,"linked to a ccNC bar takes the bar colour");
        set(p,"bar","5w");
        check(Looks.tint(p,"notice",false)==0xff353638 && "linked".equals(Looks.get(p,"notice")),"linked follows a 5W bar");
        set(p,"bar","pleos");
        check("pleos".equals(p.getString("notice-style",null)) && Looks.tint(p,"notice",true)==0,"linked to a Pleos bar becomes Pleos");
        check("pleos".equals(p.getString("ui-style",null)) && "linked".equals(Looks.get(p,"split")),"linked widget becomes Pleos with the bar");
        check("ccnc".equals(p.getString("voice-style",null)) && "ccnc".equals(Looks.get(p,"voice")),"an unlinked element ignores the bar");
        set(p,"bar","custom",0xabcdef);
        check("ccnc".equals(p.getString("notice-style",null)) && Looks.tint(p,"notice",true)==0xffabcdef,"linked follows a custom bar");
        check("ccnc".equals(p.getString("ui-style",null)) && p.getInt("palette-light",-1)==3,"linked widget goes back to the ccNC shape");
        // Pleos on an element.
        set(p,"notice","pleos");check("pleos".equals(p.getString("notice-style",null)) && Looks.tint(p,"notice",true)==0,"Pleos has no tint");
        // Changed from the split settings screen afterwards: the stored look no longer matches.
        p.edit().putString("ui-style","pleos");
        check("pleos".equals(Looks.get(p,"split")),"a style changed elsewhere wins over the stored look");
        p.edit().putString("ui-style","ccnc").putInt("palette-light",1);
        check("5w".equals(Looks.get(p,"split")),"a palette changed elsewhere wins over the stored look");
        check(!Looks.value("voice","5w") && !Looks.value("drawer","linked") && Looks.value("voice","pleos") && Looks.value("drawer","ccnc"),"voice recognition and app drawer: ccNC or Pleos only");
        p.edit().putString("look-voice","5w");check("ccnc".equals(Looks.get(p,"voice")) && Looks.tint(p,"voice",true)==0,"an older stored colour look for voice is read as its shape");
        check(!Looks.value("bar","linked") && Looks.value("split","linked") && !Looks.value("split","blue"),"value checks");
        System.out.println("Looks tests passed");
    }
}
