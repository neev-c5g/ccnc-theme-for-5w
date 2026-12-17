package kr.blackr.split.hook;

import android.graphics.drawable.GradientDrawable;

/**
 * Banner, call screen and widget colours. ccNC keeps the earlier values; Pleos uses the final
 * colours taken from the user's Pleos screen captures (2026-12-16): blue #35a8ed accent, white text on it.
 */
final class UiColors {
    private UiColors(){}
    static boolean pleos(){return BluetoothConnectionNotice.CORNER==24;}
    /** Screen / widget background. */
    static int background(boolean light,int ccnc){return pleos()?(light?0xffffffff:0xff131417):ccnc;}
    // 2026-12-17: ccNC in white mode is the ccNC slate with light text (it was an almost white card).
    static int card(boolean light){return pleos()?(light?0xfff0f0f3:0xff313236):(light?0xff45545f:0xff34445a);}
    /** Sets card colour, and in Pleos the 1dp edge line. */
    static void card(GradientDrawable d,boolean light){
        d.setColor(card(light));
        if(pleos())d.setStroke(1,edge(light));
    }
    static int edge(boolean light){return light?0xffe4e4e8:0xff444549;}
    static int text(boolean light){return pleos()?(light?0xff141414:0xfff4f5f8):(light?0xfff5f6f4:0xfff1f5f7);}
    static int sub(boolean light){return pleos()?(light?0xff656468:0xff9e9fa4):(light?0xffd5dce0:0xffaebdc6);}
    static int accent(boolean light){return pleos()?0xff35a8ed:(light?0xff8edcf4:0xff80ceef);}
    static int onAccent(boolean light){return pleos()?0xffffffff:(light?0xffffffff:0xff10202a);}
    static int timer(boolean light){return (accent(light)&0x00ffffff)|(light?0x99000000:0xb3000000);}
    static int button(boolean light,boolean pressed){
        if(pleos())return light?(pressed?0xffcfd0d2:0xffe4e4e8):(pressed?0xff55575f:0xff44464e);
        return light?(pressed?0xffd5dfdf:0xfff4f3f1):(pressed?0xff414e56:0xff262d34);
    }
    static int buttonText(boolean light){return pleos()?text(light):(light?0xff34474b:0xffe3ebed);}
    static int buttonEdge(boolean light){return pleos()?edge(light):(light?0xff939c9e:0xff69737b);}
    static int glyph(boolean light){return pleos()?text(light):(light?0xff24343a:0xffffffff);}
}
