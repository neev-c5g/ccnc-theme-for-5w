package kr.blackr.split.media;
import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import splitmedia.FeedLifecycle;
import splitmedia.MediaSnapshot;
import splitmedia.StockBluetoothFeed;
/** Single feed per process; only active while selected and known to be on Bluetooth. */
public final class BluetoothMediaController {
 public interface Listener {void onMedia(MediaSnapshot value);void onArtwork(String title,byte[] data);void onBluetoothArtwork(String title,android.graphics.Bitmap image);void onUnavailable();void onSourceMode(int mode,boolean avOff);}
 private final Context context;private final Handler ui;private final Listener listener;private final HandlerThread thread;private final Handler worker;
 private final StockBluetoothFeed feed;private volatile int mode=-1;private volatile long sampled=-1;private volatile Boolean disabled;private volatile boolean selected;private boolean running;private long generation,lastCommand;
 private final StockMetadataFeed metadata;
 private BluetoothPanelState panelState;
 private String callbackTitle;
 private String lastDiagnostic="";
 public BluetoothMediaController(Context context,Handler ui,final Listener listener){

  this.context=context;this.ui=ui;this.listener=listener;thread=new HandlerThread("split-media-probe");thread.start();worker=new Handler(thread.getLooper());
  metadata=new StockMetadataFeed(context,listener,ui,worker);
  try { panelState=new BluetoothPanelState(context.getClassLoader()); } catch(Exception|LinkageError e){android.util.Log.w("CustomSplitMedia","Bluetooth panel unavailable",e);}
  feed=new StockBluetoothFeed(context,ui,new StockBluetoothFeed.Mode(){public int current(){return FeedLifecycle.shouldRun(true,mode,disabled,SystemClock.elapsedRealtime(),sampled)?mode:-1;}},new StockBluetoothFeed.Listener(){public void onSnapshot(MediaSnapshot value){callbackTitle=value.title;listener.onMedia(value);}});
 }
 public void start(){if(selected)return;selected=true;generation++;ui.post(watchdog);poll();}
 private void poll(){if(!selected)return;final long token=generation;worker.post(new Runnable(){public void run(){final StockMediaMode.Sample sample=StockMediaMode.read(context);final long when=SystemClock.elapsedRealtime();ui.post(new Runnable(){public void run(){
  if(!selected||token!=generation)return;mode=sample.mode;disabled=sample.disabled;sampled=when;
  boolean fresh=SystemClock.elapsedRealtime()-sampled<=2500;
  boolean avOff=fresh && Boolean.TRUE.equals(disabled);
  int displayMode=fresh && !avOff ? mode : -1;
  metadata.select(displayMode,sampled);listener.onSourceMode(displayMode,avOff);
  boolean want=FeedLifecycle.shouldRun(true,mode,disabled,SystemClock.elapsedRealtime(),sampled);
  String diagnostic="mode="+mode+" avDisabled="+disabled+" selected="+selected+" shouldRun="+want;if(!diagnostic.equals(lastDiagnostic)){lastDiagnostic=diagnostic;android.util.Log.i("CustomSplitMedia",diagnostic);}
  if(want&&!running){running=feed.start(context.getClassLoader());android.util.Log.i("CustomSplitMedia","feed_started="+running);if(!running)listener.onUnavailable();else try{android.content.Intent request=new android.content.Intent("com.hkmc.request.widgetupdate");request.setPackage("com.daudio.av.app.btaudio.ui");context.sendBroadcast(request);}catch(RuntimeException ignored){}}
  else if(!want){if(running)feed.stop();running=false;}
  if(displayMode==54 && panelState!=null){try{panelState.read(listener,callbackTitle);}catch(RuntimeException|IllegalAccessException ignored){}}else callbackTitle=null;
  ui.postDelayed(next,1000);
 }});}});}
 private final Runnable next=new Runnable(){public void run(){poll();}};
 private final Runnable watchdog=new Runnable(){public void run(){if(!selected)return;if(sampled<0||SystemClock.elapsedRealtime()-sampled>2500){metadata.select(-1,0);listener.onSourceMode(-1,false);}if(running&&!FeedLifecycle.shouldRun(true,mode,disabled,SystemClock.elapsedRealtime(),sampled)){feed.stop();running=false;mode=-1;disabled=null;listener.onUnavailable();}ui.postDelayed(this,500);}};
 public void stop(){if(!selected&&!running)return;selected=false;callbackTitle=null;generation++;ui.removeCallbacks(next);ui.removeCallbacks(watchdog);feed.stop();running=false;mode=-1;disabled=null;sampled=-1;metadata.select(-1,0);listener.onSourceMode(-1,false);listener.onUnavailable();}
 private boolean current() {
  long age=SystemClock.elapsedRealtime()-sampled;
  return selected && sampled>=0 && age>=0 && age<=2500 && !Boolean.TRUE.equals(disabled);
 }
 private String playerPackage() {
  switch(mode) {
   case 2: case 3: case 4: return "com.hkmc.av.app.radioge";
   case 49: return "com.daudio.av.app.usbmusic";
   case 54: return "com.daudio.av.app.btaudio.ui";
   case 115: return "com.daudio.app.dipo";
   case 116: return "com.google.android.projection.sink";
   case 129: return "com.hkmc.av.app.naturesound";
   case 131: case 132: return "com.daudio.app.musicstreaming";
   default: return null;
  }
 }
 public boolean canOpen(){return current() && playerPackage()!=null;}
 public void openPlayer(){
  if(!canOpen())return;
  try {
   android.content.Intent launch=context.getPackageManager().getLaunchIntentForPackage(playerPackage());
   if(launch!=null)context.startActivity(launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
   else android.util.Log.w("CustomSplitMedia","No launcher for mode "+mode);
  } catch(RuntimeException failure){android.util.Log.w("CustomSplitMedia","Player launch failed",failure);}
 }
 public boolean canSkip(){return canOpen();}
 public boolean canToggle(){return canSkip() || (current() && running && feed.canToggle());}
 public void toggle(){command(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);}
 public void skip(boolean forward){command(forward?android.view.KeyEvent.KEYCODE_MEDIA_NEXT:android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS);}
 private void command(final int key){
  final int source=mode;
  boolean toggle=key==android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
  long now=SystemClock.elapsedRealtime();
  if(!(toggle?canToggle():canSkip()) || now-lastCommand<400)return;
  lastCommand=now;
  worker.post(new Runnable(){public void run(){
   if(!current() || mode!=source)return;
   if(source==115 && key==android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE){CarPlayControlBridge.request(context);return;}
   if(source==54 && key==android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE && feed.canToggle()){feed.toggle();return;}
   if(key!=android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE){
    // 5W maps the theme's previous/next controls to CHANNEL_UP / CHANNEL_DOWN.
    sendTrackKey(key==android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS?166:167);
    return;
   }
   android.media.AudioManager audio=(android.media.AudioManager)context.getSystemService(Context.AUDIO_SERVICE);
   if(audio==null)return;
   long when=SystemClock.uptimeMillis();
   try {
    audio.dispatchMediaKeyEvent(new android.view.KeyEvent(when,when,android.view.KeyEvent.ACTION_DOWN,key,0));
    audio.dispatchMediaKeyEvent(new android.view.KeyEvent(when,SystemClock.uptimeMillis(),android.view.KeyEvent.ACTION_UP,key,0));
   }catch(RuntimeException failure){android.util.Log.w("CustomSplitMedia","Media key failed",failure);}
  }});
 }
 private void sendTrackKey(int code){
  try{
   Class<?> type=Class.forName("android.hardware.input.InputManager");
   Object manager=type.getMethod("getInstance").invoke(null);
   java.lang.reflect.Method send=type.getMethod("injectInputEvent",android.view.InputEvent.class,int.class);
   long down=SystemClock.uptimeMillis();
   for(int action:new int[]{android.view.KeyEvent.ACTION_DOWN,android.view.KeyEvent.ACTION_UP})
    send.invoke(manager,new android.view.KeyEvent(down,SystemClock.uptimeMillis(),action,code,0),0);
  }catch(Exception|LinkageError e){android.util.Log.w("CustomSplitMedia","Track command unavailable",e);}
 }
 public void close(){stop();thread.quit();}
}
