package dev.neev.ccnc_media;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

/** Short-lived, permission-protected camera state for the split-screen process. */
final class SurroundStatusPublisher {
 private final Context context;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private boolean enabled,fullscreen;
 private Boolean reverse;
 private int mode=-1;
 private final Runnable heartbeat=new Runnable(){public void run(){publish();}};
 SurroundStatusPublisher(Context context){this.context=context;}
 void update(boolean enabled,boolean fullscreen,Boolean reverse,int mode){
  this.enabled=enabled;this.fullscreen=fullscreen;this.reverse=reverse;this.mode=mode;publish();
 }
 private void publish(){
  handler.removeCallbacks(heartbeat);
  boolean allowed=enabled&&!fullscreen&&Boolean.FALSE.equals(reverse)&&(mode==3||mode==22);
  Intent i=new Intent("dev.blackr.ccnc.shortcuts.SURROUND_STATUS");
  i.setPackage("com.mobis.splitscreen.right");i.putExtra("allowed",allowed);
  i.putExtra("time",SystemClock.elapsedRealtime());
  try{context.sendBroadcast(i,"android.permission.STATUS_BAR_SERVICE");}catch(RuntimeException ignored){}
  if(allowed)handler.postDelayed(heartbeat,1000);
 }
}
