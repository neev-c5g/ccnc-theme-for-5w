package kr.blackr.split;

import android.content.SharedPreferences;

/**
 * One look per element (the user 2026-12-18): bar, split widget, notices, voice recognition and app drawer
 * each take "ccnc", "5w", "pleos", "custom" or "linked" (follow the bar; not for the bar itself).
 * The shape is Pleos only for "pleos"; the other values keep the ccNC shape and change the colour.
 * The older settings (ui-style, palette-*, voice-style, drawer-style) are still what the screens read:
 * {@link #apply} writes them from the looks, and a look that no longer matches them is read from them.
 */
public final class Looks {
    private Looks(){}
    public static final String[] ELEMENTS={"bar","split","notice","voice","drawer"};
    static final String[] VALUES={"ccnc","5w","pleos","custom","linked"};
    static final int DEFAULT_RGB=0xff3a82e4;
    static boolean element(String el){for(String e:ELEMENTS)if(e.equals(el))return true;return false;}
    static boolean value(String el,String v){
        if(v==null || ("bar".equals(el) && "linked".equals(v)))return false;
        // the user 2026-12-18: voice recognition and the app drawer are ccNC or Pleos only.
        if(("voice".equals(el)||"drawer".equals(el)) && !"ccnc".equals(v) && !"pleos".equals(v))return false;
        for(String x:VALUES)if(x.equals(v))return true;
        return false;
    }
    static String key(String el){return "look-"+el;}
    static String styleKey(String el){
        return "split".equals(el)?"ui-style":"notice".equals(el)?"notice-style":"voice".equals(el)?"voice-style" // PanelConfigProvider.VOICE_STYLE / DRAWER_STYLE
                :"drawer".equals(el)?"drawer-style":null;
    }
    /** The ccNC / Pleos shape the screens use now. Notices followed the widget style before they had their own. */
    static boolean stylePleos(SharedPreferences p,String el){
        String key=styleKey(el);if(key==null)return false;
        String fallback="notice".equals(el)?p.getString("ui-style","pleos"):"pleos";
        return "pleos".equals(p.getString(key,fallback));
    }
    private static int paletteIndex(String v){return "5w".equals(v)?1:"custom".equals(v)?2:"linked".equals(v)?3:0;}
    public static String get(SharedPreferences p,String el){
        String stored=p.getString(key(el),null);
        if("bar".equals(el))return value(el,stored)?stored:"ccnc";
        if(value(el,stored)){
            String follow="linked".equals(stored)?get(p,"bar"):stored;
            boolean pleos="pleos".equals(follow);
            // Changed since from the split settings screen: believe what the screens use.
            boolean same=pleos==stylePleos(p,el)
                    && (pleos || !"split".equals(el) || paletteIndex(stored)==p.getInt("palette-light",0));
            if(same)return stored;
        }
        if(stylePleos(p,el))return "pleos";
        if("split".equals(el)){int i=p.getInt("palette-light",0);return i==1?"5w":i==2?"custom":i==3?"linked":"ccnc";}
        return "ccnc";
    }
    public static int rgb(SharedPreferences p,String el){return p.getInt(key(el)+"-rgb",DEFAULT_RGB)|0xff000000;}
    static String effective(SharedPreferences p,String el){String v=get(p,el);return "linked".equals(v)?get(p,"bar"):v;}
    public static boolean pleos(SharedPreferences p,String el){return "pleos".equals(effective(p,el));}
    static int barColor(SharedPreferences p,boolean light){
        String bar=get(p,"bar");
        if("5w".equals(bar))return light?0xfff5f2f0:0xff353638;
        if("pleos".equals(bar))return light?0xffffffff:0xff131417;
        if("custom".equals(bar))return rgb(p,"bar");
        return light?0xff50616d:0xff26343e;
    }
    /** Background that replaces the element's own; 0 keeps its own colours (ccNC and Pleos). */
    public static int tint(SharedPreferences p,String el,boolean light){
        String v=get(p,el);
        if("linked".equals(v))return "pleos".equals(get(p,"bar"))?0:barColor(p,light);
        if("5w".equals(v))return light?0xfff5f2f0:0xff353638;
        if("custom".equals(v))return rgb(p,el);
        return 0;
    }
    /** Stores one look and brings the older settings in line with all of them. */
    static void store(SharedPreferences p,SharedPreferences.Editor e,String el,String v,int rgb,boolean hasRgb){
        e.putString(key(el),v);
        if(hasRgb)e.putInt(key(el)+"-rgb",rgb|0xff000000);
        String bar="bar".equals(el)?v:get(p,"bar");
        for(String other:ELEMENTS){
            if("bar".equals(other))continue;
            String look=other.equals(el)?v:("bar".equals(el)&&"linked".equals(p.getString(key(other),null))?"linked":get(p,other));
            String follow="linked".equals(look)?bar:look;
            boolean pleos="pleos".equals(follow);
            // Only the changed element, and the ones following a changed bar, are rewritten.
            if(!other.equals(el) && !("bar".equals(el)&&"linked".equals(look)))continue;
            e.putString(key(other),look);
            e.putString(styleKey(other),pleos?"pleos":"ccnc");
            if("split".equals(other) && !pleos){
                int index=paletteIndex(look);
                int colour=other.equals(el)&&hasRgb?rgb|0xff000000:rgb(p,other);
                for(String k:new String[]{"palette-light","palette-dark"}){e.putInt(k,index);if(index==2)e.putInt(k+"-rgb",colour);}
            }
        }
    }
}
