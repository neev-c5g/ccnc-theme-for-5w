package dev.neev.ccnc_media;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

/** The split host supplies an expiring status only while its custom panel is actually reserved. */
final class CustomSplitBarState {
 private static final Uri URI=Uri.parse("content://kr.blackr.customsplit.config");
 private CustomSplitBarState(){}
 static final class Snapshot { final boolean active,preparing,configured,allowOtherApps; Snapshot(boolean a,boolean p,boolean c,boolean o){active=a;preparing=p;configured=c;allowOtherApps=o;} }
 static Snapshot read(Context context){
  try{Bundle state=context.getContentResolver().call(URI,"theme_bar_state",null,null);return state==null?new Snapshot(false,false,false,false):new Snapshot(state.getBoolean("active",false),state.getBoolean("preparing",false),state.getBoolean("configured",false),state.getBoolean("allow_other_apps",false));}
  catch(RuntimeException ignored){return new Snapshot(false,false,false,false);}catch(LinkageError ignored){return new Snapshot(false,false,false,false);}
 }
 static void report(Context context,boolean visible){
  try{Bundle data=new Bundle();data.putBoolean("visible",visible);context.getContentResolver().call(URI,"theme_bar_visible",null,data);}
  catch(RuntimeException ignored){}catch(LinkageError ignored){}
 }
}
