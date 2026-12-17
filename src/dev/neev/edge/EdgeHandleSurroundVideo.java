package dev.neev.edge;

import android.appwidget.AppWidgetHostView;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.net.Credentials;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.widget.ImageView;
import java.io.DataInputStream;
import java.io.IOException;

/** Displays only fresh frames from the privileged local producer. UI-thread lifecycle. */
final class EdgeHandleSurroundVideo {
 private static final String SOCKET="ccnc.surround.v1";
 private final Handler ui=new Handler(Looper.getMainLooper());
 private AppWidgetHostView host;
 private ImageView image;
 private View fullscreen;
 private Bitmap bitmap; private volatile int generation; private volatile LocalSocket socket;
 private final Runnable reportFrame;
 private BitmapDrawable drawable;
 private long assignedTime=-1, drawnTime=-1;
 EdgeHandleSurroundVideo(Runnable reportFrame){this.reportFrame=reportFrame;}
 long drawnFrameTime(){
  if(image==null || !image.isShown() || !image.isAttachedToWindow() || image.getDrawable()!=drawable
     || image.getWindowVisibility()!=View.VISIBLE || image.getWidth()<=0 || image.getHeight()<=0)return -1;
  return EdgeHandleSurroundFrames.freshTime(drawnTime,SystemClock.elapsedRealtime())?drawnTime:-1;
 }
 private void bindBitmap(){
  bitmap=Bitmap.createBitmap(EdgeHandleSurroundFrames.WIDTH,EdgeHandleSurroundFrames.HEIGHT,Bitmap.Config.ARGB_8888);
  drawable=new BitmapDrawable(image.getResources(),bitmap){
   @Override public void draw(Canvas canvas){
    super.draw(canvas);
    if(this!=drawable || drawnTime==assignedTime || assignedTime<0 || getBounds().isEmpty())return;
    drawnTime=assignedTime;
    ui.removeCallbacks(reportFrame);
    ui.post(reportFrame);
   }
  };
 }
 private final Object frameLock=new Object(); private EdgeHandleSurroundFrames.Frame pending; private int pendingToken; private boolean deliveryPosted;
 private static final EdgeHandleSurroundFrames.Clock CLOCK=new EdgeHandleSurroundFrames.Clock(){public long now(){return SystemClock.elapsedRealtime();}};
 private final Runnable deliver=new Runnable(){@Override public void run(){
  EdgeHandleSurroundFrames.Frame frame;int token;
  synchronized(frameLock){frame=pending;token=pendingToken;pending=null;deliveryPosted=false;}
  if(frame!=null)display(token,frame);
 }};
 private final Runnable clear=new Runnable(){@Override public void run(){clearImage();}};

 void update(AppWidgetHostView next){
  if(next==host && (next==null || (image!=null && image.isAttachedToWindow()
       && fullscreen!=null && fullscreen.isAttachedToWindow())))return;
  stop();
  if(next==null)return;
  try {
   String provider=next.getAppWidgetInfo().provider.getPackageName();
   android.content.res.Resources resources=next.getContext().getPackageManager().getResourcesForApplication(provider);
   int imageId=resources.getIdentifier("surround_video","id",provider);
   int buttonId=resources.getIdentifier("surround_fullscreen","id",provider);
   View video=next.findViewById(imageId);
   View button=next.findViewById(buttonId);
   if(!(video instanceof ImageView) || button==null || !button.hasOnClickListeners())return;
   // Keep the actual RemoteViews button: its PendingIntent belongs to the provider.
   host=next;
   image=(ImageView)video;
   fullscreen=button;
   final int token=++generation;
   Thread worker=new Thread(new Runnable(){@Override public void run(){readFrames(token);}},"ccnc-surround-video");
   worker.setDaemon(true);worker.start();
  }catch(android.content.pm.PackageManager.NameNotFoundException e){stop();}
  catch(RuntimeException e){stop();}catch(OutOfMemoryError e){stop();}
 }
 private void readFrames(final int token){
  while(generation==token){
   LocalSocket candidate=new LocalSocket();
   try {
    socket=candidate;candidate.connect(new LocalSocketAddress(SOCKET,LocalSocketAddress.Namespace.ABSTRACT));
    Credentials peer=candidate.getPeerCredentials();
    if(peer==null || peer.getUid()!=0)throw new IOException("untrusted producer");
    candidate.setSoTimeout(700);DataInputStream input=new DataInputStream(candidate.getInputStream());
    EdgeHandleSurroundFrames reader=new EdgeHandleSurroundFrames();
    while(generation==token){
     EdgeHandleSurroundFrames.Frame frame=reader.read(input,CLOCK);
     enqueue(token,frame);
    }
   }catch(IOException ignored){}catch(RuntimeException ignored){}catch(OutOfMemoryError ignored){}
   finally {try{candidate.close();}catch(IOException ignored){}if(socket==candidate)socket=null;}
   ui.post(new Runnable(){@Override public void run(){if(generation==token)clearImage();}});
   if(generation!=token)break;
   try{Thread.sleep(1000);}catch(InterruptedException ignored){break;}
  }
 }
 private void enqueue(int token,EdgeHandleSurroundFrames.Frame frame){
  synchronized(frameLock){
   if(generation!=token)return;pending=frame;pendingToken=token;
   if(!deliveryPosted){deliveryPosted=true;ui.post(deliver);}
  }
 }
 private void display(int token,EdgeHandleSurroundFrames.Frame frame){
  if(generation!=token || fullscreen==null || image==null)return;
  ui.removeCallbacks(clear);
  long now=SystemClock.elapsedRealtime();
  if(frame.kind!=EdgeHandleSurroundFrames.VIDEO || !EdgeHandleSurroundFrames.fresh(frame,now)){clearImage();return;}
  try {
   if(bitmap==null)bindBitmap();
   bitmap.setPixels(frame.pixels,0,EdgeHandleSurroundFrames.WIDTH,0,0,EdgeHandleSurroundFrames.WIDTH,EdgeHandleSurroundFrames.HEIGHT);
   assignedTime=frame.time;image.setImageDrawable(drawable);drawable.invalidateSelf();image.setVisibility(View.VISIBLE);fullscreen.setVisibility(View.VISIBLE);
   ui.postDelayed(clear,Math.max(1,EdgeHandleSurroundFrames.MAX_AGE_MS-(now-frame.time)));
  }catch(RuntimeException e){clearImage();}catch(OutOfMemoryError e){clearImage();}
 }
 private void clearImage(){
  boolean hadFrame=drawnTime>=0;assignedTime=-1;drawnTime=-1;ui.removeCallbacks(reportFrame);
  if(hadFrame)reportFrame.run();
  ui.removeCallbacks(clear);if(image!=null){image.setImageDrawable(null);image.setVisibility(View.GONE);}if(fullscreen!=null)fullscreen.setVisibility(View.GONE);}
 void stop(){
  generation++;LocalSocket old=socket;socket=null;if(old!=null)try{old.close();}catch(IOException ignored){}
  synchronized(frameLock){pending=null;deliveryPosted=false;ui.removeCallbacks(deliver);}
  clearImage();
  host=null;fullscreen=null;image=null;drawable=null;bitmap=null;
 }
}
