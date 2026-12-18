package dev.neev.ccnc_media;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Binder;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/** Media changes outside navigation; projection screens and the navigation host use their own UI. */
final class GlobalMediaNotice {
 private final ModContext mod;private final LoadedApp app;private final Context context;private final Handler ui=new Handler(Looper.getMainLooper());
 private int pendingMode=Integer.MIN_VALUE,lastMode=Integer.MIN_VALUE,cacheMode=Integer.MIN_VALUE;private String lastTitle,lastArtist,pendingTitle,pendingArtist,cachedTitle,cachedArtist;private byte[] pendingArt;private WindowManager wm;private FrameLayout root;private LinearLayout panel;
 /** Melon/Genie art reaches this process through the split status, not the widget broadcast (the user 2026-12-16):
  the notice waits up to ART_WAIT_MS for it, then shows anyway and fills the cover when it comes. */
 /** Same width as the bottom bar's media area (BottomBarLayout.MEDIA_FRACTION .245 of 1920 = 470; it was 515, the user 2026-12-18). */
 static final int NOTICE_WIDTH=470;
 /** The cover is drawn 85 px wide: it is decoded down to about this size, not at the sender's size (the user 2026-12-18). */
 static final int COVER_PX=128;
 static final long ART_WAIT_MS=600,REPEAT_MS=8000;private byte[] seenArt,shownArt;private long shownAt;private boolean presented;private String artArtist;private TextView shownArtist;private String artSong;private byte[] artBytes;private long artAt,pendingAt;private ImageView cover;private String shownTitle;
 private final Runnable present=new Runnable(){public void run(){show();}};
 private final Runnable hide=new Runnable(){public void run(){if(panel==null)return;final View old=panel;old.animate().translationY(85).setDuration(350).withEndAction(new Runnable(){public void run(){if(panel==old)remove();}}).start();}};
 private final Runnable check=new Runnable(){public void run(){if(root==null)return;if(!mod.enabled()||!allowedForeground()){remove();return;}ui.postDelayed(this,200);}};
 private GlobalMediaNotice(ModContext m,LoadedApp a){mod=m;app=a;context=a.context;}
 static void install(ModContext mod,LoadedApp app){if(app.context==null)return;try{GlobalMediaNotice n=new GlobalMediaNotice(mod,app);n.register();n.hookBluetooth();n.hookStreamingArt();}catch(RuntimeException e){mod.log("Global media notice unavailable");}catch(LinkageError e){mod.log("Global media notice unavailable");}}
 private void register(){IntentFilter f=new IntentFilter();f.addAction("com.hkmc.radio.widgetupdate");f.addAction("com.hkmc.audio.usb.widgetupdate");f.addAction("com.hkmc.dipoaudio.widgetupdate");f.addAction("com.hkmc.gpmaudio.widgetupdate");f.addAction("com.hkmc.genie_music.widgetupdate");f.addAction("com.hkmc.melon_music.widgetupdate");context.registerReceiver(new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){receive(i);}},f);}
 private boolean accepted(int mode,String action){return (mode==2||mode==3||mode==4)&&"com.hkmc.radio.widgetupdate".equals(action)||mode==49&&"com.hkmc.audio.usb.widgetupdate".equals(action)||mode==115&&"com.hkmc.dipoaudio.widgetupdate".equals(action)||mode==116&&"com.hkmc.gpmaudio.widgetupdate".equals(action)||mode==131&&"com.hkmc.genie_music.widgetupdate".equals(action)||mode==132&&"com.hkmc.melon_music.widgetupdate".equals(action);}
 private void receive(Intent intent){try{if(!mod.enabled()||intent==null)return;int mode=AndroidRealMode.read(app.classLoader);if(!accepted(mode,intent.getAction()))return;if(cacheMode!=mode){cacheMode=mode;cachedTitle=null;cachedArtist=null;}
  if(mode==2||mode==3||mode==4){if(intent.hasExtra("frq_total")){float f=intent.getFloatExtra("frq_total",Float.NaN);if(!Float.isNaN(f)&&!Float.isInfinite(f)){String band=intent.getStringExtra("radio_mode");String name=(band==null?"FM":band)+" "+String.format(java.util.Locale.US,"%.1f",f);if(!name.equals(cachedTitle))cachedArtist=null;cachedTitle=name;}}if(intent.hasExtra("broad_name"))cachedArtist=intent.getStringExtra("broad_name");}
  else{if(intent.hasExtra("filename")){String name=intent.getStringExtra("filename");if(name==null||!name.equals(cachedTitle))cachedArtist=null;cachedTitle=name;}if(intent.hasExtra("artist_name"))cachedArtist=intent.getStringExtra("artist_name");}
  byte[] art=intent.getByteArrayExtra("artwork_raw_image");if(art!=null&&(art.length==0||art.length>524288))art=null;/* the split widget's limit; covers over 128 KB were dropped (2026-12-18) */update(mode,cachedTitle,cachedArtist,art);
 }catch(RuntimeException ignored){}catch(LinkageError ignored){}}
 private void hookBluetooth(){try{Class<?> status=Class.forName("com.hkmc.splitaidl.BtAudioSplitStatus",false,app.classLoader),receiver=Class.forName("com.mobis.splitscreen.right.k.w",false,app.classLoader);final Field title=status.getDeclaredField("mSongTitle"),artist=status.getDeclaredField("mArtistName");title.setAccessible(true);artist.setAccessible(true);Method m=receiver.getDeclaredMethod("updateBtAudioSplitStatus",status);m.setAccessible(true);Bridge.hookMethod(m,new MethodHook(){@Override protected void beforeHookedMethod(Param p){try{if(!mod.enabled()||Binder.getCallingUid()!=1000||p.args==null||p.args.length!=1||AndroidRealMode.read(app.classLoader)!=54)return;final String name=(String)title.get(p.args[0]),performer=(String)artist.get(p.args[0]);ui.post(new Runnable(){public void run(){update(54,name,performer,null);}});}catch(Exception ignored){}catch(LinkageError ignored){}}});}catch(Exception e){mod.log("Global Bluetooth notice unavailable");}catch(LinkageError e){mod.log("Global Bluetooth notice unavailable");}}
 private void update(int mode,String name,String performer,byte[] art){if(name==null||name.trim().isEmpty()||name.length()>256||(performer!=null&&performer.length()>256))return;if(mode!=lastMode){ui.removeCallbacks(present);pendingTitle=null;remove();lastMode=mode;lastTitle=name;lastArtist=performer;return;}boolean changed=lastTitle!=null&&(!name.equals(lastTitle)||!same(performer,lastArtist));lastTitle=name;lastArtist=performer;
  // The cover often comes in a later update for the same title: put it on the notice that is up (the user 2026-12-18: art went missing).
  // Car log 2026-12-18 13:54 (CarPlay, this broadcast): the title change comes without a cover; the real cover
  // follows about 0.1 s later under the new title, when it is not too large (it was dropped above 128 KB). When the
  // next skip is pressed a blank cover (18307 bytes) is sent under the outgoing title. So a cover belongs to the
  // notice only when it comes under that notice's own title, and the first one stays.
  boolean newArt=art!=null&&!Arrays.equals(art,seenArt);
  if(newArt)seenArt=art.clone();
  if(changed||newArt)android.util.Log.i("ccNCMediaNotice","update mode="+mode+" title="+name+" artist="+performer+" art="+(art==null?-1:art.length)+" changed="+changed+" up="+(root!=null)+" shown="+shownTitle);
  if(art!=null&&!changed){
   if(!presented&&name.equals(pendingTitle)&&pendingArt==null){pendingArt=art.clone();android.util.Log.i("ccNCMediaNotice","cover for pending "+art.length);}
   else if(root!=null&&cover!=null&&name.equals(shownTitle)&&shownArt==null){Bitmap b=decode(art);if(b!=null){cover.setImageBitmap(b);shownArt=art;android.util.Log.i("ccNCMediaNotice","cover filled "+art.length);}}
  }
  if(!changed)return;
  // the user 2026-12-18 (the notice came up twice): a source sends the new title first and its artist a moment later.
  // For the title already on the notice (or just shown) only the artist line is filled in; it is not shown again.
  if(name.equals(shownTitle)&&android.os.SystemClock.elapsedRealtime()-shownAt<REPEAT_MS){String who=real(mode==115?BottomMediaView.CarPlayBadge.artist(performer):performer);pendingArtist=who;return;}
  presented=false;pendingMode=mode;pendingTitle=name;pendingArtist=real(mode==115?BottomMediaView.CarPlayBadge.artist(performer):performer);if(pendingArtist==null&&(mode==131||mode==132)&&matches(artSong,name))pendingArtist=real(artArtist);pendingArt=art==null?null:art.clone();pendingAt=android.os.SystemClock.elapsedRealtime();boolean streaming=mode==131||mode==132;if(pendingArt==null&&streaming&&artBytes!=null&&matches(artSong,name))pendingArt=artBytes;ui.removeCallbacks(present);ui.postDelayed(present,pendingArt==null&&streaming?ART_WAIT_MS:250);}
 private static boolean matches(String a,String b){if(a==null||b==null)return false;a=a.trim();b=b.trim();return a.length()>0&&b.length()>0&&(a.equals(b)||a.contains(b)||b.contains(a));}
 private void hookStreamingArt(){try{final Class<?> status=Class.forName("com.hkmc.splitaidl.MusicStreamingSplitStatus",false,app.classLoader);Class<?> owner=Class.forName("com.mobis.splitscreen.right.k.w",false,app.classLoader);final Field image=status.getDeclaredField("mAlbumArt"),title=status.getDeclaredField("mSongTitle"),singer=status.getDeclaredField("mArtistName");image.setAccessible(true);title.setAccessible(true);singer.setAccessible(true);Method m=owner.getDeclaredMethod("updateMusicStreamingSplitStatus",status);m.setAccessible(true);Bridge.hookMethod(m,new MethodHook(){@Override protected void beforeHookedMethod(Param p){try{if(!mod.enabled()||Binder.getCallingUid()!=1000||p.args==null||p.args.length!=1||!status.isInstance(p.args[0]))return;int mode=AndroidRealMode.read(app.classLoader);if(mode!=131&&mode!=132)return;Object a=image.get(p.args[0]),n=title.get(p.args[0]),who=singer.get(p.args[0]);if(!(n instanceof String))return;byte[] raw=a instanceof byte[]?(byte[])a:null;final byte[] data=raw!=null&&raw.length>=32&&raw.length<=524288?raw.clone():null;final String song=(String)n,artist=who instanceof String?(String)who:null;ui.post(new Runnable(){public void run(){artistArrived(song,artist);if(data!=null)artArrived(song,data);}});}catch(Exception ignored){}catch(LinkageError ignored){}}});}catch(Exception e){mod.log("media notice artwork unavailable");}catch(LinkageError e){mod.log("media notice artwork unavailable");}}
 private void artistArrived(String song,String artist){String who=real(artist);if(who==null)return;artArtist=who;if(artSong==null||!matches(song,artSong))artSong=song;
  if(pendingTitle!=null&&pendingArtist==null&&matches(song,pendingTitle))pendingArtist=who;
  if(root!=null&&shownArtist!=null&&matches(song,shownTitle)&&(shownArtist.getText()==null||shownArtist.getText().length()==0))shownArtist.setText(who);}
 private void artArrived(String song,byte[] data){if(data!=null&&Arrays.equals(data,artBytes)&&matches(song,artSong))return;artSong=song;artBytes=data;artAt=android.os.SystemClock.elapsedRealtime();
  if(pendingTitle!=null&&!presented&&pendingArt==null&&root==null&&(matches(song,pendingTitle)||artAt>=pendingAt)){pendingArt=data;ui.removeCallbacks(present);ui.post(present);return;}
  if(root!=null&&cover!=null&&cover.getDrawable()==null&&(matches(song,shownTitle)||artAt-pendingAt<5000)){Bitmap b=decode(data);if(b!=null)cover.setImageBitmap(b);}}
 private static Bitmap decode(byte[] art){if(art==null)return null;BitmapFactory.Options b=new BitmapFactory.Options();b.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(art,0,art.length,b);if(b.outWidth<=0||b.outHeight<=0||b.outWidth>4096||b.outHeight>4096)return null;BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=Math.max(1,Math.max(b.outWidth,b.outHeight)/COVER_PX);return BitmapFactory.decodeByteArray(art,0,art.length,o);}
 static String real(String artist){if(artist==null)return null;String t=artist.trim();if(t.isEmpty()||t.contains("정보 없음")||t.equalsIgnoreCase("unknown")||t.equalsIgnoreCase("<unknown>")||t.contains("Unknown Artist"))return null;return t;}
 private static boolean same(String a,String b){return a==b||(a!=null&&a.equals(b));}
 private boolean allowedForeground(){try{ActivityManager manager=(ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);List<ActivityManager.RunningTaskInfo> tasks=manager==null?null:manager.getRunningTasks(1);if(tasks==null||tasks.isEmpty()||tasks.get(0).topActivity==null)return false;String pkg=tasks.get(0).topActivity.getPackageName();return GlobalNoticePolicy.canShow(pkg);}catch(RuntimeException e){return false;}}
 private void show(){if(!mod.enabled()||!allowedForeground()||pendingTitle==null)return;remove();try{wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);if(wm==null)return;android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(metrics);if(metrics.widthPixels!=1920||metrics.heightPixels!=720)return;boolean light=(UiStyle.uiMode(context.getResources().getConfiguration().uiMode)&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_NO;
  root=new FrameLayout(context);root.setClipChildren(true);root.setOnTouchListener(new View.OnTouchListener(){public boolean onTouch(View v,MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_DOWN){v.setVisibility(View.INVISIBLE);ui.post(new Runnable(){public void run(){remove();}});}return true;}});
  panel=new LinearLayout(context);panel.setOrientation(LinearLayout.HORIZONTAL);panel.setGravity(Gravity.CENTER_VERTICAL);panel.setBackgroundColor(light?0xffe4e6e8:0xff333537);shownArt=pendingArt;android.util.Log.i("ccNCMediaNotice","show title="+pendingTitle+" art="+(pendingArt==null?-1:pendingArt.length));cover=new ImageView(context);shownTitle=pendingTitle;shownAt=android.os.SystemClock.elapsedRealtime();presented=true;cover.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.setBackgroundColor(light?0xffccd0d3:0xff3b404b);if(pendingArt!=null){BitmapFactory.Options b=new BitmapFactory.Options();b.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(pendingArt,0,pendingArt.length,b);if(b.outWidth>0&&b.outHeight>0&&b.outWidth<=4096&&b.outHeight<=4096){BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=Math.max(1,Math.max(b.outWidth,b.outHeight)/COVER_PX);Bitmap bitmap=BitmapFactory.decodeByteArray(pendingArt,0,pendingArt.length,o);if(bitmap!=null)cover.setImageBitmap(bitmap);}}panel.addView(cover,new LinearLayout.LayoutParams(85,-1));
  if(pendingMode==115)BottomMediaView.CarPlayBadge.addTo(panel,light);
  LinearLayout details=new LinearLayout(context);details.setOrientation(LinearLayout.VERTICAL);details.setGravity(Gravity.CENTER_VERTICAL);details.setPadding(9,0,9,0);panel.addView(details,new LinearLayout.LayoutParams(0,-1,1));TextView title=text(19,light?0xff30383b:0xffffffff),artist=text(16,light?0xff5c6568:0xffe2e7ec);title.setText(pendingTitle);artist.setText(pendingArtist==null?"":pendingArtist);shownArtist=artist;details.addView(title,new LinearLayout.LayoutParams(-1,-2));details.addView(artist,new LinearLayout.LayoutParams(-1,-2));root.addView(panel,new FrameLayout.LayoutParams(-1,-1));
  WindowManager.LayoutParams p=new WindowManager.LayoutParams(NOTICE_WIDTH,85,WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.LEFT;p.x=1920-NOTICE_WIDTH;p.y=635;p.setTitle("ccNC Media Notice");panel.setTranslationY(85);wm.addView(root,p);final View current=panel;panel.animate().translationY(0).setDuration(350).withEndAction(new Runnable(){public void run(){if(panel==current)ui.postDelayed(hide,TransientNotice.DWELL_MS);}}).start();ui.postDelayed(check,200);
 }catch(RuntimeException e){remove();}catch(OutOfMemoryError e){remove();}catch(LinkageError e){remove();}}
 private TextView text(int size,int color){TextView t=new TextView(context);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create("devicedefault",Typeface.NORMAL));t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.MARQUEE);t.setMarqueeRepeatLimit(-1);t.setSelected(true);return t;}
 private void remove(){ui.removeCallbacks(hide);ui.removeCallbacks(check);if(panel!=null)panel.animate().cancel();if(root!=null&&wm!=null)try{wm.removeViewImmediate(root);}catch(RuntimeException ignored){}root=null;panel=null;wm=null;cover=null;shownArtist=null;}
}
