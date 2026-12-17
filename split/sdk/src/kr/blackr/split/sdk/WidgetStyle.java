package kr.blackr.split.sdk;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;

/**
 * The user's look (ccNC or Pleos) and the matching corner radii, so a widget can round its
 * own buttons and cards like the host. Read it from the subscription; outside a subscription
 * (for example a full-screen app) call {@link #query(Context)}.
 */
public final class WidgetStyle {
    public final String name;
    /** Windows, panels and large buttons, in px on the 1920x720 screen (density 160: px = dp). */
    public final int cornerRadius;
    /** Small elements such as app icons. */
    public final int smallCornerRadius;

    private WidgetStyle(String name){
        this.name=WidgetProtocol.STYLE_PLEOS.equals(name)?WidgetProtocol.STYLE_PLEOS:WidgetProtocol.STYLE_CCNC;
        boolean pleos=isPleos();
        cornerRadius=pleos?24:10;
        smallCornerRadius=pleos?14:10;
    }

    public boolean isPleos(){return WidgetProtocol.STYLE_PLEOS.equals(name);}

    public static WidgetStyle of(String name){return new WidgetStyle(name);}

    /** From a SUBSCRIBE message; older hosts send no style and mean ccNC. */
    public static WidgetStyle fromSubscription(Bundle data){
        return new WidgetStyle(data==null?null:data.getString(WidgetProtocol.KEY_UI_STYLE));
    }

    /** Asks the host directly. Returns ccNC when the host is missing or does not answer. Not on the UI thread. */
    public static WidgetStyle query(Context context){
        try{
            Bundle out=context.getContentResolver().call(Uri.parse(WidgetProtocol.CONFIG_URI),WidgetProtocol.CALL_STYLE,null,null);
            return new WidgetStyle(out==null?null:out.getString(WidgetProtocol.RESULT_STYLE));
        }catch(RuntimeException missing){return new WidgetStyle(null);}
    }

    /**
     * One of the host's shared projection icons (WidgetProtocol.SHARED_ICON_*), tinted, or null
     * when the host is not installed. Use it instead of shipping your own copy.
     */
    public static Drawable sharedIcon(Context context,String name,int tint){
        try{
            Resources res=context.createPackageContext(WidgetProtocol.HOST_PACKAGE,0).getResources();
            int id=res.getIdentifier(name,"drawable",WidgetProtocol.HOST_PACKAGE);
            if(id==0)return null;
            Drawable d=res.getDrawable(id).mutate();
            d.setColorFilter(tint,android.graphics.PorterDuff.Mode.SRC_IN);
            return d;
        }catch(Exception | LinkageError missing){return null;}
    }
}
