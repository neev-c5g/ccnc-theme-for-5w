package dev.neev.edge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

/** Fail closed when the camera process stops sending authenticated fresh state. */
final class EdgeHandleSurroundStatus {
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final Runnable onLost;
 private long expires;
 private final Runnable expire=new Runnable(){public void run(){if(!allowed())onLost.run();}};
 EdgeHandleSurroundStatus(Context context,Runnable onLost){
  this.onLost=onLost;
  if(context==null)return;
  try{context.registerReceiver(new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
   long now=SystemClock.elapsedRealtime(),sent=i.getLongExtra("time",-1);
   handler.removeCallbacks(expire);
   if(!i.getBooleanExtra("allowed",false)||sent<0||sent>now||now-sent>1000){clear();return;}
   expires=sent+2500;handler.postDelayed(expire,Math.max(1,expires-now));
  }},new IntentFilter("dev.blackr.ccnc.shortcuts.SURROUND_STATUS"),"android.permission.STATUS_BAR_SERVICE",null);}catch(RuntimeException ignored){}
 }
 boolean allowed(){return expires>SystemClock.elapsedRealtime();}
 void clear(){expires=0;handler.removeCallbacks(expire);onLost.run();}
}
