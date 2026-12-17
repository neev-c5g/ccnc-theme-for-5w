package dev.blackr.ccnc.shortcuts;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Explicit non-exported receiver, reachable through the widget's PendingIntent. */
public final class SurroundFullscreen extends BroadcastReceiver {
 static final String ACTION="dev.blackr.ccnc.shortcuts.SURROUND_FULLSCREEN";
 @Override public void onReceive(Context context,Intent intent) {
  if(intent==null || !ACTION.equals(intent.getAction()))return;
  context.sendBroadcast(new Intent(ACTION).setPackage("com.hkmc.system.app.rearcamera"));
 }
}
