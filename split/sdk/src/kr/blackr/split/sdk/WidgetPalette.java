package kr.blackr.split.sdk;

import android.os.Bundle;

/** Colors supplied by the host, or explicitly chosen by a widget provider. */
public final class WidgetPalette {
    public final int background, foreground, accent, buttonBackground, buttonForeground;

    private WidgetPalette(int background,int foreground,int accent,int buttonBackground,int buttonForeground){
        this.background=background;this.foreground=foreground;this.accent=accent;
        this.buttonBackground=buttonBackground;this.buttonForeground=buttonForeground;
    }

    public static WidgetPalette automatic(int background){
        double luminance=0;
        double[] weights={.2126,.7152,.0722};
        for(int i=0;i<3;i++){
            double channel=((background>>(16-8*i))&255)/255.0;
            luminance+=weights[i]*(channel<=.04045?channel/12.92:Math.pow((channel+.055)/1.055,2.4));
        }
        boolean light=luminance>.179;
        int foreground=light?0xff121619:0xffffffff;
        // 2026-12-17: accent is the ccNC blue (was a green that matched neither style).
        return new WidgetPalette(background,foreground,light?0xff08799c:0xff80ceef,0x44778990,foreground);
    }

    /** Handles earlier v1 hosts that send only a light/dark theme. */
    public static WidgetPalette fromSubscription(Bundle data){
        boolean light=data!=null&&WidgetProtocol.THEME_LIGHT.equals(data.getString(WidgetProtocol.KEY_THEME));
        int background=data!=null?data.getInt(WidgetProtocol.KEY_PANEL_COLOR,light?0xff45545f:0xff20242b):(light?0xff45545f:0xff20242b);
        WidgetPalette fallback=automatic(background);
        if(data==null)return fallback;
        return new WidgetPalette(background,
                data.getInt(WidgetProtocol.KEY_FOREGROUND_COLOR,fallback.foreground),
                data.getInt(WidgetProtocol.KEY_ACCENT_COLOR,fallback.accent),
                data.getInt(WidgetProtocol.KEY_BUTTON_COLOR,fallback.buttonBackground),
                data.getInt(WidgetProtocol.KEY_BUTTON_FOREGROUND_COLOR,fallback.buttonForeground));
    }

    /** Providers can use fixed colors instead of following the host palette. */
    public static WidgetPalette fixed(int background,int foreground,int accent,int buttonBackground,int buttonForeground){
        return new WidgetPalette(background,foreground,accent,buttonBackground,buttonForeground);
    }
}
