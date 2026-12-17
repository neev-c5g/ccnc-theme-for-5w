package dev.neev.edge;

import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.SystemClock;

/** Sends selected-widget geometry only to the system camera process. */
final class EdgeHandleSurroundPublisher {
 private static final String ACTION="dev.blackr.ccnc.shortcuts.SURROUND_BOUNDS";
 private final Context context; private Rect last; private long lastSent; private boolean lastFresh;
 EdgeHandleSurroundPublisher(Context context){this.context=context;}
 long nextPulseDelay(long now){return lastFresh?Math.max(1,200-(now-lastSent)):200;}
 void update(Rect bounds,long frameTime) {
  if(context==null)return;
  long now=SystemClock.elapsedRealtime();
  boolean same=last==null?bounds==null:last.equals(bounds);
  boolean fresh=bounds!=null && EdgeHandleSurroundFrames.freshTime(frameTime,now);
  if(same && fresh==lastFresh && (bounds==null || now-lastSent<(fresh?200:2000)))return;
  Intent intent=new Intent(ACTION).setPackage("com.hkmc.system.app.rearcamera");
  intent.putExtra("selected",bounds!=null);intent.putExtra("time",now);
  intent.putExtra("fresh",fresh);intent.putExtra("frameTime",fresh?frameTime:-1L);
  if(bounds!=null){intent.putExtra("left",bounds.left);intent.putExtra("top",bounds.top);
   intent.putExtra("right",bounds.right);intent.putExtra("bottom",bounds.bottom);}
  try{context.sendBroadcast(intent);last=bounds==null?null:new Rect(bounds);lastSent=now;lastFresh=fresh;}
  catch(RuntimeException ignored){lastSent=now;}
 }
}
