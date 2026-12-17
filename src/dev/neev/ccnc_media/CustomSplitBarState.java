package dev.neev.ccnc_media;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

/** The split host supplies an expiring status only while its custom panel is actually reserved. */
final class CustomSplitBarState {
 private static final Uri URI=Uri.parse("content://kr.blackr.customsplit.config");
 private CustomSplitBarState(){}
 private static volatile int inset;
 private static volatile boolean railShown;
 private static volatile long insetUntil;
 static boolean railShown(){return android.os.SystemClock.elapsedRealtime()<insetUntil&&railShown;}
 static int railInset(){return android.os.SystemClock.elapsedRealtime()<insetUntil?inset:0;}
 static final class Snapshot { final boolean active,preparing,configured,allowOtherApps; Snapshot(boolean a,boolean p,boolean c,boolean o){active=a;preparing=p;configured=c;allowOtherApps=o;} }
 static Snapshot read(Context context){
  long start=android.os.SystemClock.elapsedRealtime();
  try{Bundle palette=new Bundle();palette.putBoolean("light5w",AppSlot.fiveW(context,true));palette.putBoolean("dark5w",AppSlot.fiveW(context,false));palette.putInt("lightRgb",AppSlot.customColor(context,true));palette.putInt("darkRgb",AppSlot.customColor(context,false));Bundle state=context.getContentResolver().call(URI,"theme_bar_state",null,palette);railShown=state!=null&&state.getBoolean("rail_shown",false);int width=state==null?0:state.getInt("rail_width",0);inset=width>0&&width<=128?width:0;insetUntil=start+2000;return state==null?new Snapshot(false,false,false,false):new Snapshot(state.getBoolean("active",false),state.getBoolean("preparing",false),state.getBoolean("configured",false),state.getBoolean("allow_other_apps",false));}
  catch(RuntimeException ignored){railShown=false;inset=0;return new Snapshot(false,false,false,false);}catch(LinkageError ignored){return new Snapshot(false,false,false,false);}
 }
 static void report(Context context,boolean visible){
  try{Bundle data=new Bundle();data.putBoolean("visible",visible);context.getContentResolver().call(URI,"theme_bar_visible",null,data);}
  catch(RuntimeException ignored){}catch(LinkageError ignored){}
 }
}
