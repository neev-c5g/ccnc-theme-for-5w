package dev.neev.ccnc_media;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Optional shortcut, using the same user-launchable-app criteria as NEMESIS home. */
final class AppSlot extends android.widget.FrameLayout {
 private static final String SHORTCUTS="dev.blackr.ccnc.shortcuts";
 private static final String PREFS="blackr_ccnc_theme", MODE="slot_mode", FAVORITE="favorite_package", POSITION="slot_position";
 private static final String SWIPE_PREFS="blackr_ccnc_swipe", SWIPE_MODE="mode", SWIPE_FAVORITE="favorite";
 private final SharedPreferences prefs;
 private final ImageView icon;
 private final Paint borderPaint=new Paint(3);
 private static java.lang.ref.WeakReference<AppSlot> attachedSlot=new java.lang.ref.WeakReference<>(null);
 private Runnable mediaAction;
 @Override protected void onAttachedToWindow(){
  super.onAttachedToWindow();
  if(mediaAction!=null)attachedSlot=new java.lang.ref.WeakReference<>(this);
 }
 @Override protected void onDetachedFromWindow(){
  if(attachedSlot.get()==this)attachedSlot.clear();
  super.onDetachedFromWindow();
 }
 private Runnable placementChanged;
 private Boolean playing;
 private final Drawable mediaIcon=new android.graphics.drawable.Drawable(){
  private final Paint paint=new Paint(3);
  public void draw(Canvas c){android.graphics.Rect b=getBounds();float s=Math.min(b.width(),b.height()),x=b.exactCenterX(),y=b.exactCenterY();paint.setColor(isLight()?0xff30383b:0xffe5eaed);if(playing==null){c.drawRect(x-s*.19f,y-s*.035f,x+s*.19f,y+s*.035f,paint);}else if(playing.booleanValue()){c.drawRoundRect(new android.graphics.RectF(x-s*.2f,y-s*.27f,x-s*.06f,y+s*.27f),s*.03f,s*.03f,paint);c.drawRoundRect(new android.graphics.RectF(x+s*.06f,y-s*.27f,x+s*.2f,y+s*.27f),s*.03f,s*.03f,paint);}else{android.graphics.Path p=new android.graphics.Path();p.moveTo(x-s*.16f,y-s*.28f);p.lineTo(x+s*.27f,y);p.lineTo(x-s*.16f,y+s*.28f);p.close();c.drawPath(p,paint);}}
  public void setAlpha(int a){} public void setColorFilter(android.graphics.ColorFilter f){} public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
 };
 private final Drawable gridIcon=new android.graphics.drawable.Drawable(){
  private final Paint paint=new Paint(3);
  public void draw(Canvas c){android.graphics.Rect b=getBounds();float s=Math.min(b.width(),b.height()),r=s*.075f,cx=b.exactCenterX(),cy=b.exactCenterY();paint.setColor(isLight()?0xff30383b:0xffe5eaed);for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++)c.drawCircle(cx+x*s*.23f,cy+y*s*.23f,r,paint);}
  public void setAlpha(int alpha){} public void setColorFilter(android.graphics.ColorFilter f){} public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
 };
 private final Drawable warmerIcon=new android.graphics.drawable.Drawable(){
  private final Paint paint=new Paint(3);
  public void draw(Canvas c){android.graphics.Rect b=getBounds();float s=Math.min(b.width(),b.height()),x=b.exactCenterX(),y=b.exactCenterY();paint.setColor(isLight()?0xff30383b:0xffe5eaed);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(s*.065f);c.drawRoundRect(new android.graphics.RectF(x-s*.25f,y-s*.12f,x+s*.25f,y+s*.29f),s*.09f,s*.09f,paint);for(int n=-1;n<=1;n++)c.drawLine(x+n*s*.16f,y-s*.42f,x+n*s*.16f,y-s*.20f,paint);paint.setStyle(Paint.Style.FILL);}
  public void setAlpha(int alpha){} public void setColorFilter(android.graphics.ColorFilter f){} public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
 };
 AppSlot(Context context){super(context);setWillNotDraw(false);prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);icon=new ImageView(context);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);LayoutParams p=new LayoutParams(52,52,Gravity.CENTER);addView(icon,p);setOnTouchListener(new OnTouchListener(){public boolean onTouch(View v,MotionEvent e){int a=e.getActionMasked();if(a==MotionEvent.ACTION_DOWN){v.animate().cancel();v.animate().scaleX(.94f).scaleY(.94f).setDuration(80).start();}else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){v.animate().cancel();v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();}return false;}});setOnClickListener(new OnClickListener(){public void onClick(View v){if("apps".equals(mode()))showApps(false);else if("favorite".equals(mode()))launch(prefs.getString(FAVORITE,""));else if("control".equals(mode())&&mediaAction!=null)mediaAction.run();else if("warm".equals(mode()))WarmerSwipe.open(activity());}});refresh();}
 @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);if(getWidth()<2||getHeight()<2)return;borderPaint.setStyle(Paint.Style.STROKE);borderPaint.setStrokeWidth(1f);borderPaint.setColor(isLight()?0xffa0a9ad:0xff849096);float x=onRight()?.5f:getWidth()-.5f;canvas.drawLine(x,0,x,getHeight(),borderPaint);}
 private boolean isLight(){return ThemeMode.isLight(getResources().getConfiguration().uiMode);}
 private String mode(){String m=prefs.getString(MODE,"none");return "apps".equals(m)||"favorite".equals(m)||"control".equals(m)||"warm".equals(m)?m:"none";}
 void setMediaAction(Runnable action){mediaAction=action;}
 void setPlacementChanged(Runnable action){placementChanged=action;}
 boolean onRight(){return "right".equals(prefs.getString(POSITION,"left"));}
 boolean isNone(){return "none".equals(mode());}
 boolean isPlaying(){return Boolean.TRUE.equals(playing);}
 void setPlaying(Boolean value){playing=value;if("control".equals(mode())){mediaIcon.invalidateSelf();icon.invalidate();}}
 void refresh(){String m=mode();BottomBarLayout.setCompact("none".equals(m));setVisibility("none".equals(m)?View.GONE:View.VISIBLE);setContentDescription("apps".equals(m)?"앱스":"control".equals(m)?"재생 또는 일시정지":"warm".equals(m)?"열선 / 통풍":"즐겨찾기 앱");Drawable d="control".equals(m)?mediaIcon:"warm".equals(m)?warmerIcon:gridIcon;if("favorite".equals(m)){try{String saved=prefs.getString(FAVORITE,""); android.content.ComponentName component=android.content.ComponentName.unflattenFromString(saved);d=component!=null?getContext().getPackageManager().getActivityIcon(component):getContext().getPackageManager().getApplicationIcon(saved);}catch(Exception ignored){}}icon.setImageDrawable(null);icon.setImageDrawable(d);invalidate();if(placementChanged!=null)placementChanged.run();}
 private Activity activity(){return getContext() instanceof Activity?(Activity)getContext():null;}
 private AlertDialog.Builder dialogBuilder(Activity a){return new AlertDialog.Builder(a,isLight()?AlertDialog.THEME_HOLO_LIGHT:AlertDialog.THEME_HOLO_DARK);}
 private int dialogTextColor(){return isLight()?0xff30383b:0xffe5eaed;}
 private ColorStateList radioTextColors(){int normal=dialogTextColor(),disabled=isLight()?0xff92999d:0xff80898d;return new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{disabled,normal});}
 @SuppressWarnings("deprecation") static SharedPreferences swipePrefs(Context c){try{Context nav=c.createPackageContext("com.mnsoft.navi",0);return nav.getSharedPreferences(SWIPE_PREFS,Context.MODE_WORLD_READABLE|Context.MODE_MULTI_PROCESS);}catch(Exception e){return null;}}
 static void runSwipe(Activity a){if(a==null||a.isFinishing())return;SharedPreferences p=swipePrefs(a);String m=p==null?"warm":p.getString(SWIPE_MODE,"warm");if("none".equals(m))return;if("warm".equals(m)){WarmerSwipe.open(a);return;}if("control".equals(m)){
  AppSlot owner=attachedSlot.get();
  if(owner!=null && owner.activity()==a && owner.mediaAction!=null)owner.mediaAction.run();
  else if("com.mnsoft.navi".equals(a.getPackageName()))StockBtControlBridge.requestToggle(a);
  else new StockBtControlBridge().togglePlayback();
  return;
 }AppSlot slot=new AppSlot(a);if("apps".equals(m))slot.showApps(false);else if("favorite".equals(m))slot.launch(p==null?"":p.getString(SWIPE_FAVORITE,""));}
 void showSettings(){final Activity a=activity();if(a==null||a.isFinishing())return;final String m=mode();
  try{
   AlertDialog.Builder builder=dialogBuilder(a);Context themed=builder.getContext();
   LinearLayout content=new LinearLayout(themed);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(32,12,32,12);
   addRouteSettings(content,themed);
   String[] labels={"사용 안 함","Apps","특정 앱","미디어 재생·일시정지","열선 / 통풍"};
   final SharedPreferences swipe=swipePrefs(a);TextView swipeTitle=new TextView(themed);swipeTitle.setTextColor(dialogTextColor());swipeTitle.setText("하단 중앙 스와이프");content.addView(swipeTitle);
   final android.widget.RadioGroup gestures=new android.widget.RadioGroup(themed);for(int i=0;i<labels.length;i++){android.widget.RadioButton b=new android.widget.RadioButton(themed);b.setTextColor(radioTextColors());b.setId(300+i);b.setText(labels[i]);gestures.addView(b);}content.addView(gestures);
   String sm=swipe==null?"warm":swipe.getString(SWIPE_MODE,"warm");gestures.check("apps".equals(sm)?301:"favorite".equals(sm)?302:"control".equals(sm)?303:"warm".equals(sm)?304:300);
   android.widget.ScrollView scroll=new android.widget.ScrollView(themed);scroll.addView(content);
   final AlertDialog dialog=builder.setTitle("추가 설정").setView(scroll).setNegativeButton("닫기",null).create();
   gestures.setOnCheckedChangeListener(new android.widget.RadioGroup.OnCheckedChangeListener(){public void onCheckedChanged(android.widget.RadioGroup g,int id){if(swipe==null)return;dialog.dismiss();if(id==302){showApps(true,true);return;}swipe.edit().putString(SWIPE_MODE,id==301?"apps":id==303?"control":id==304?"warm":"none").commit();}});
   dialog.show();
   final android.view.Window window=dialog.getWindow();
   if(window!=null){
     android.util.DisplayMetrics display=new android.util.DisplayMetrics();
     a.getWindowManager().getDefaultDisplay().getRealMetrics(display);
     int maxHeight=display.heightPixels-170;
     if(maxHeight>0){window.setGravity(Gravity.CENTER);window.setLayout(window.getAttributes().width,maxHeight);}
   }
  }catch(RuntimeException ignored){}
 }
 private static final String ROUTE_STYLE = "route_button_style", ROUTE_TARGET = "route_button_target";
 private static final String[] ROUTE_TARGETS = {"Apps", "미디어 재생·일시정지", "설정", "특정 앱"};
 RouteBarView.Placement routePlacement() {
  try { return RouteBarView.Placement.valueOf(prefs.getString(ROUTE_STYLE, "STOCK")); }
  catch (IllegalArgumentException ignored) { return RouteBarView.Placement.STOCK; }
 }
 private void addRouteSettings(LinearLayout content, Context themed) {
  android.widget.Button open = new android.widget.Button(themed);
  String[] titles={"기본 뒤로가기","뒤로가기 아이콘 유지 · 기능 변경","기능에 맞게 아이콘 변경","정보 칸 오른쪽에 원형 버튼 추가"};
  open.setText("표시 방식　"+titles[routePlacement().ordinal()]);
  if(routePlacement()!=RouteBarView.Placement.STOCK) open.append("\n실행 대상　"+routeTarget());
  content.addView(open);
  open.setOnClickListener(v -> {
   String[] styles = {"기본 뒤로가기", "뒤로가기 아이콘 유지 · 기능 변경", "기능에 맞게 아이콘 변경", "정보 칸 오른쪽에 원형 버튼 추가"};
   dialogBuilder(activity()).setTitle("표시 방식").setSingleChoiceItems(styles, routePlacement().ordinal(), (d, index) -> {
    d.dismiss();
    RouteBarView.Placement selected = RouteBarView.Placement.values()[index];
    if (selected == RouteBarView.Placement.STOCK) {
     prefs.edit().putString(ROUTE_STYLE, selected.name()).apply(); open.setText("표시 방식　"+titles[selected.ordinal()]);
     return;
    }
    dialogBuilder(activity()).setTitle("실행 대상").setItems(ROUTE_TARGETS, (t, n) -> {
     if (n == 3) {
      List<Entry> entries = apps();
      String[] labels = new String[entries.size()];
      for (int j = 0; j < labels.length; j++) labels[j] = entries.get(j).label;
      dialogBuilder(activity()).setTitle("특정 앱").setItems(labels, (a, j) ->
       saveRouteAction(open,selected,entries.get(j).pkg,titles[index],entries.get(j).label)).setNegativeButton("취소", null).show();
     } else saveRouteAction(open,selected,ROUTE_TARGETS[n],titles[index],ROUTE_TARGETS[n]);
    }).setNegativeButton("취소", null).show();
   }).setNegativeButton("닫기", null).show();
  });
 }
 private void saveRouteAction(android.widget.Button open,RouteBarView.Placement style,String target,String title,String label) {
  open.setText("표시 방식　"+title+"\n실행 대상　"+label);
  prefs.edit().putString(ROUTE_STYLE, style.name()).putString(ROUTE_TARGET, target).apply();
 }
 String routeTarget() { return prefs.getString(ROUTE_TARGET, "Apps"); }
 void runRouteShortcut() {
  String target = prefs.getString(ROUTE_TARGET, "Apps");
  if ("Apps".equals(target)) showApps(false);
  else if ("설정".equals(target)) showSettings();
  else if ("미디어 재생·일시정지".equals(target)) { if (mediaAction != null) mediaAction.run(); }
  else launch(target);
 }
 private static final class Entry{final String pkg,label;final Drawable icon;Entry(String p,String l,Drawable i){pkg=p;label=l;icon=i;}}
 private List<Entry> apps(){PackageManager pm=getContext().getPackageManager();List<Entry> out=new ArrayList<Entry>();List<String> seen=new ArrayList<String>();Intent q=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  try{addDirect(out,pm,"com.nemesis.manager","com.nemesis.manager.MainActivity","NEMESIS");addDirect(out,pm,"hmgapi.app","hmgapi.app.MainActivity","HMG-API");for(ResolveInfo ri:pm.queryIntentActivities(q,0)){if(ri.activityInfo==null||ri.activityInfo.applicationInfo==null||!ri.activityInfo.exported||!ri.activityInfo.enabled||!ri.activityInfo.applicationInfo.enabled)continue;String p=ri.activityInfo.packageName;int flags=ri.activityInfo.applicationInfo.flags;if((flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0||seen.contains(p)||SHORTCUTS.equals(p)||"com.nemesis.manager".equals(p)||"hmgapi.app".equals(p))continue;Intent launch=pm.getLaunchIntentForPackage(p);if(launch==null)continue;seen.add(p);CharSequence label=ri.loadLabel(pm);Drawable icon=ri.loadIcon(pm);String key=SHORTCUTS.equals(p)?new android.content.ComponentName(p,ri.activityInfo.name).flattenToString():p;out.add(new Entry(key,label==null?p:label.toString(),icon));}}catch(RuntimeException ignored){}
  Collections.sort(out,new Comparator<Entry>(){public int compare(Entry a,Entry b){return a.label.compareToIgnoreCase(b.label);}});return out;
 }
 private void addDirect(List<Entry> out,PackageManager pm,String pkg,String cls,String label){try{android.content.ComponentName c=new android.content.ComponentName(pkg,cls);android.content.pm.ActivityInfo info=pm.getActivityInfo(c,0);if(!info.enabled||!info.exported)return;out.add(new Entry(c.flattenToString(),label,info.loadIcon(pm)));}catch(PackageManager.NameNotFoundException ignored){}catch(RuntimeException ignored){}}
 private void showApps(final boolean choose){showApps(choose,false);}
 private void showApps(final boolean choose,final boolean forSwipe) {
  final Activity a=activity();
  if(a==null||a.isFinishing())return;
  final List<Entry> list=apps();
  if(list.isEmpty()){Toast.makeText(a,"실행 가능한 앱이 없습니다",Toast.LENGTH_SHORT).show();return;}
  final ArrayList<String> labels=new ArrayList<>(),keys=new ArrayList<>();
  for(Entry e:list){labels.add(e.label);keys.add(e.pkg);}
  final String heading=choose?"즐겨찾기 앱 선택":"Apps";
  final AppSlotSheet.Listener selection=index->{
   if(index<0||index>=list.size()||a.isFinishing()||a.isDestroyed())return;
   Entry e=list.get(index);
   if(choose&&forSwipe){
    SharedPreferences sp=swipePrefs(a);
    if(sp!=null)sp.edit().putString(SWIPE_FAVORITE,e.pkg).putString(SWIPE_MODE,"favorite").apply();
   }else if(choose){
    prefs.edit().putString(FAVORITE,e.pkg).putString(MODE,"favorite").apply();
    refresh();
   }else launch(e.pkg);
  };
  Runnable local=()->{
   if(a.isFinishing()||a.isDestroyed())return;
   try{AppSlotSheet.show(a,null,isLight(),heading,labels,keys,selection);}
   catch(android.view.WindowManager.BadTokenException ignored){}
  };
  if(android.provider.Settings.System.getInt(a.getContentResolver(),"split_screen_status",0)!=1){
   local.run();return;
  }
  AppSlotSplitPicker.open(a,isLight(),heading,labels,keys,selection,local);
 }
 private void launch(String pkg){try{android.content.ComponentName c=android.content.ComponentName.unflattenFromString(pkg);Intent i=c!=null?new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(c):getContext().getPackageManager().getLaunchIntentForPackage(pkg);if(i==null)throw new IllegalStateException();i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);getContext().startActivity(i);}catch(RuntimeException e){Toast.makeText(getContext(),"앱을 열 수 없습니다. 설정에서 다시 선택해 주세요.",Toast.LENGTH_SHORT).show();}}
}
