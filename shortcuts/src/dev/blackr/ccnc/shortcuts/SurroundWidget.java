package dev.blackr.ccnc.shortcuts;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** RemoteViews page registered in the HMG split-screen panel. */
public final class SurroundWidget extends AppWidgetProvider {
 @Override public void onUpdate(Context context,AppWidgetManager manager,int[] ids) {
  for(int id:ids) {
   RemoteViews views=new RemoteViews(context.getPackageName(),R.layout.surround_widget);
   Intent fullscreen=new Intent(context,SurroundFullscreen.class).setAction(SurroundFullscreen.ACTION);
   views.setOnClickPendingIntent(R.id.surround_fullscreen,PendingIntent.getBroadcast(context,id,fullscreen,PendingIntent.FLAG_UPDATE_CURRENT));
   manager.updateAppWidget(id,views);
  }
 }
}
