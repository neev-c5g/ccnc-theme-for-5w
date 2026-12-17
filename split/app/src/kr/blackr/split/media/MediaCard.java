package kr.blackr.split.media;
import android.content.Context;import android.graphics.Color;import android.graphics.Typeface;import android.graphics.drawable.GradientDrawable;import android.text.TextUtils;import android.view.Gravity;import android.view.View;import android.widget.Button;import android.widget.LinearLayout;import android.widget.ProgressBar;import android.widget.TextView;
/** Full-page media presentation; unverified controls and times remain disabled/unknown. */
public final class MediaCard extends LinearLayout {
 public enum Playback { UNKNOWN, PLAYING, PAUSED }
 private static final Typeface VEHICLE_REGULAR = vehicleRegular();
 private static Typeface vehicleRegular() {
  try { return Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf"); }
  catch (RuntimeException unavailable) { return Typeface.create("devicedefault",Typeface.NORMAL); }
 }
 private final LinearLayout times,controls,artworkRow;
 private final TextView offMessage;
 private final TextView title,artist,artwork,elapsed,total;private final Button toggle,previous,next;private final ProgressBar progress;
 private enum Source {
  OFF(null,"꺼짐"), FM("fm", "FM 라디오"), AM("am", "AM 라디오"), USB("usb", "USB 오디오"),
  BLUETOOTH("bluetooth", "블루투스 오디오"), NATURE("nature", "자연의 소리"),
  GENIE("genie", "지니뮤직"), MELON("melon", "멜론"),
  CARPLAY("carplay", "Apple CarPlay"), ANDROID_AUTO("android_auto", "Android Auto");

  final String resourceName, label;
  Source(String resourceName, String label) {
   this.resourceName = resourceName;
   this.label = label;
  }
  static Source forMode(int mode) {
   switch (mode) {
    case 2: case 3: return FM;
    case 4: return AM;
    case 49: return USB;
    case 54: return BLUETOOTH;
    case 115: return CARPLAY;
    case 116: return ANDROID_AUTO;
    case 129: return NATURE;
    case 131: return GENIE;
    case 132: return MELON;
    default: return null;
   }
  }
 }

 private final android.graphics.Rect labelInk = new android.graphics.Rect();
 private Source source;
 private android.graphics.drawable.Drawable sourceBadge;
 private final android.graphics.Paint headerPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
 private int carPlayTint;
 private int headerTextColor, dividerColor, projectionTint;

 public void setSourceMode(int mode) {
  setSourceMode(mode,false);
 }
 public void setSourceMode(int mode,boolean avOff) {
  Source nextSource = avOff ? Source.OFF : Source.forMode(mode);
  if (nextSource == source) return;
  if(source==Source.OFF || avOff)clear();
  source = nextSource;
  int normal=avOff?View.GONE:View.VISIBLE;
  boolean radio=source==Source.FM || source==Source.AM;
  positionStationButtons(radio);
  artworkRow.setVisibility(normal);title.setVisibility(normal);
  controls.setVisibility(avOff||radio?View.GONE:View.VISIBLE);
  offMessage.setVisibility(avOff?View.VISIBLE:View.GONE);
  toggle.setVisibility(source==Source.FM || source==Source.AM ? View.GONE : View.VISIBLE);
  boolean live=avOff || source==Source.FM || source==Source.AM || source==Source.NATURE;
  artist.setVisibility((avOff || source==Source.NATURE)?View.GONE:View.VISIBLE);
  times.setVisibility(live?View.GONE:View.VISIBLE);
  progress.setVisibility(live?View.GONE:View.VISIBLE);
  sourceBadge = null;
  if (source != null) {
   headerPaint.getTextBounds(source.label, 0, source.label.length(), labelInk);
   if(source==Source.OFF){invalidate();return;}
   String pkg = "kr.blackr.customsplit";
   try {
    android.content.res.Resources res = getContext().getPackageManager().getResourcesForApplication(pkg);
    int id = res.getIdentifier("media_source_" + source.resourceName, "drawable", pkg);
    if (id != 0) {
     sourceBadge = res.getDrawable(id).mutate();
     if(source==Source.BLUETOOTH){
      android.graphics.drawable.Drawable background=getBackground();
      int ink=background instanceof android.graphics.drawable.ColorDrawable
       ?ProjectionInk.forBackground(((android.graphics.drawable.ColorDrawable)background).getColor()):carPlayTint;
      sourceBadge.setColorFilter(ink,android.graphics.PorterDuff.Mode.SRC_IN);
     } else if(source==Source.CARPLAY || source==Source.ANDROID_AUTO)
      sourceBadge.setColorFilter(source==Source.CARPLAY?carPlayTint:projectionTint,android.graphics.PorterDuff.Mode.SRC_IN);
    }
   } catch (android.content.pm.PackageManager.NameNotFoundException | android.content.res.Resources.NotFoundException ignored) {}
  }
  invalidate();
 }

 @Override protected void dispatchDraw(android.graphics.Canvas canvas) {
  super.dispatchDraw(canvas);
  if (source == null) return;
  int left = dp(24), size = dp(50), top = (dp(68) - size) / 2;
  if (sourceBadge != null) {
   int inset=(source==Source.CARPLAY || source==Source.ANDROID_AUTO)?Math.round(size*.18f):0;
   sourceBadge.setBounds(left+inset, top+inset, left+size-inset, top+size-inset);
   sourceBadge.draw(canvas);
  }
  headerPaint.setColor(headerTextColor);
  float baseline = top + size / 2f - labelInk.exactCenterY();
  canvas.drawText(source.label, source==Source.OFF ? left : left + size + dp(6), baseline, headerPaint);
  headerPaint.setColor(dividerColor);
  canvas.drawRect(left, dp(68), getWidth() - left, dp(68) + 1, headerPaint);
 }
    private static boolean needsDarkText(int c){return Color.red(c)*299+Color.green(c)*587+Color.blue(c)*114>145000;}
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 public MediaCard(Context c,boolean light){this(c,light,light?0xff45545f:0xff20242b);}
 public MediaCard(Context c,boolean light,int background){super(c);setOrientation(VERTICAL);setGravity(Gravity.CENTER);setPadding(dp(32),dp(80),dp(32),0);setBackgroundColor(background);boolean pale=needsDarkText(background);int primary=pale?0xff162027:light?0xfff5f6f4:Color.WHITE,secondary=pale?0xff29353a:light?0xffd5dce0:0xffa9b8bc;
  carPlayTint=ProjectionInk.forBackground(background);
  projectionTint=carPlayTint;
  headerTextColor=primary; dividerColor=light?0xffd6d6d6:0xff414850;
  headerPaint.setTypeface(VEHICLE_REGULAR);
  headerPaint.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,18,getResources().getDisplayMetrics()));
  artworkRow=new LinearLayout(c);artworkRow.setGravity(Gravity.CENTER);
  artwork=new TextView(c);artwork.setTag("artwork");artwork.setText("");artwork.setBackground(new MusicGlyph(light?0xff485258:secondary,light));emptyArtwork=artwork.getBackground();artwork.setTextSize(44);artwork.setTextColor(secondary);artwork.setGravity(Gravity.CENTER);GradientDrawable square=new GradientDrawable();square.setColor(light?0xffdedfdd:0xff41454b);square.setCornerRadius(dp(8));LayoutParams art=new LayoutParams(dp(148),dp(148));artworkRow.addView(artwork,art);LayoutParams artRowParams=new LayoutParams(-1,-2);artRowParams.bottomMargin=dp(16);addView(artworkRow,artRowParams);
  title=text(c,"title",24,primary);addView(title,new LayoutParams(-1,-2));artist=text(c,"artist",17,secondary);LayoutParams a=new LayoutParams(-1,-2);a.topMargin=dp(3);addView(artist,a);
  progress=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);progress.setTag("progress");progress.setMax(1000);progress.setProgress(0);progress.setEnabled(false);android.graphics.drawable.GradientDrawable rail=new GradientDrawable(),fill=new GradientDrawable();rail.setColor(light?0xffd6d6d6:0xff666a70);fill.setColor(0xff4d92b5);rail.setCornerRadius(dp(3));fill.setCornerRadius(dp(3));android.graphics.drawable.LayerDrawable track=new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{rail,new android.graphics.drawable.ClipDrawable(fill,Gravity.LEFT,android.graphics.drawable.ClipDrawable.HORIZONTAL)});track.setId(0,android.R.id.background);track.setId(1,android.R.id.progress);progress.setProgressDrawable(track);LayoutParams bar=new LayoutParams(-1,dp(8));bar.topMargin=dp(22);addView(progress,bar);
  times=new LinearLayout(c);elapsed=text(c,"elapsed",12,secondary);elapsed.setGravity(Gravity.LEFT);total=text(c,"total",12,secondary);total.setGravity(Gravity.RIGHT);times.addView(elapsed,new LayoutParams(0,-2,1));times.addView(total,new LayoutParams(0,-2,1));addView(times,new LayoutParams(-1,-2));
  controls=new LinearLayout(c);controls.setGravity(Gravity.CENTER);previous=button(c,"⏮",primary);previous.setTag("previous");previous.setEnabled(false);toggle=button(c,"▶",primary);toggle.setTag("toggle");toggle.setEnabled(false);next=button(c,"⏭",primary);next.setTag("next");next.setEnabled(false);controls.addView(previous,new LayoutParams(dp(62),dp(56)));controls.addView(toggle,new LayoutParams(dp(62),dp(56)));controls.addView(next,new LayoutParams(dp(62),dp(56)));LayoutParams row=new LayoutParams(-1,dp(56));row.topMargin=dp(12);addView(controls,row);
  offMessage=text(c,"av_off",24,primary);
  offMessage.setText("Media Off");
  // Android 4's hardware path renderer can cache the small triangle before
  // scaling it; rasterize this static vector at its final view size instead.
  offMessage.setLayerType(View.LAYER_TYPE_SOFTWARE,null);
  // A custom or 5W light surface can be nearly white. Keep the same dark
  // foreground used by the title there so the Media Off glyph remains visible.
  android.graphics.drawable.Drawable glyph=new OffGlyph(pale?primary:light?0xffd5dce0:0xffe4edf1);
  glyph.setBounds(0,0,dp(141),dp(141));
  offMessage.setCompoundDrawables(null,glyph,null,null);
  offMessage.setVisibility(View.GONE);
  addView(offMessage,new LayoutParams(-2,-2));
  controls.setTranslationY(-dp(10));clear();
 }
 /** Keep the stock previous/next handlers when switching between music and radio. */
 private void positionStationButtons(boolean radio){
  LinearLayout target=radio?artworkRow:controls;
  if(previous.getParent()==target)return;
  ((LinearLayout)previous.getParent()).removeView(previous);
  ((LinearLayout)next.getParent()).removeView(next);
  int size=dp(56);
  LayoutParams left=new LayoutParams(radio?size:dp(62),size);
  LayoutParams right=new LayoutParams(radio?size:dp(62),size);
  if(radio){left.rightMargin=dp(11);right.leftMargin=dp(11);}
  target.addView(previous,0,left);
  target.addView(next,right);
  float offset=radio?dp(28):0;
  previous.setTranslationY(offset);
  next.setTranslationY(offset);
 }
 @Override protected void onMeasure(int widthSpec,int heightSpec){
  if(MeasureSpec.getMode(heightSpec)==MeasureSpec.EXACTLY && artwork!=null){
   LayoutParams art=(LayoutParams)artwork.getLayoutParams();
   art.width=art.height=dp(source==Source.FM||source==Source.AM?141:148);
   super.onMeasure(widthSpec,heightSpec);
   int used=getPaddingTop()+getPaddingBottom();
   for(int i=0;i<getChildCount();i++){
    View child=getChildAt(i);
    if(child.getVisibility()==View.GONE)continue;
    LayoutParams lp=(LayoutParams)child.getLayoutParams();
    used+=child.getMeasuredHeight()+lp.topMargin+lp.bottomMargin;
   }
   int excess=used-MeasureSpec.getSize(heightSpec);
   if(excess<=0)return;
   art.width=art.height=Math.max(1,art.height-excess);
  }
  super.onMeasure(widthSpec,heightSpec);
 }
 private TextView text(Context c,String tag,int size,int color){TextView v=new TextView(c);v.setTypeface(VEHICLE_REGULAR);v.setTag(tag);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER);v.setMaxLines(1);v.setEllipsize(TextUtils.TruncateAt.END);return v;}
 private Button button(Context c,String value,int color){Button b=new MediaButton(c,color);b.setText(value);b.setTextColor(color);b.setTextSize(20);b.setAllCaps(false);b.setBackgroundColor(Color.TRANSPARENT);return b;}
 private static final android.graphics.Bitmap[] SAMPLE_BITMAPS = new android.graphics.Bitmap[4];
 private static synchronized android.graphics.Bitmap sampleBitmap(int id){
  if(id<0 || id>=SAMPLE_BITMAPS.length)return null;
  if(SAMPLE_BITMAPS[id]!=null)return SAMPLE_BITMAPS[id];
  String[] data={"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"};byte[] bytes=android.util.Base64.decode(data[id],android.util.Base64.DEFAULT);
  SAMPLE_BITMAPS[id]=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length);
  return SAMPLE_BITMAPS[id];}
 private static void sampleDraw(android.graphics.Canvas canvas,android.graphics.Bitmap bitmap,float cx,float cy,float maxSize,int color){if(bitmap==null)return;float factor=maxSize/Math.max(bitmap.getWidth(),bitmap.getHeight());float w=bitmap.getWidth()*factor,h=bitmap.getHeight()*factor;android.graphics.Paint p=new android.graphics.Paint(3);p.setColorFilter(new android.graphics.PorterDuffColorFilter(color,android.graphics.PorterDuff.Mode.SRC_IN));canvas.drawBitmap(bitmap,null,new android.graphics.RectF(cx-w/2,cy-h/2,cx+w/2,cy+h/2),p);}
 private static final class MusicGlyph extends android.graphics.drawable.Drawable {private final android.graphics.Paint p=new android.graphics.Paint(3);private final int color,bg;MusicGlyph(int color,boolean light){this.color=color;this.bg=light?0xffdedfdd:0xff41454b;}public int getIntrinsicWidth(){return 100;}public int getIntrinsicHeight(){return 100;}public void draw(android.graphics.Canvas c){android.graphics.Rect b=getBounds();c.save();c.translate(b.left,b.top);p.setColor(bg);c.drawRoundRect(new android.graphics.RectF(0,0,b.width(),b.height()),12,12,p);sampleDraw(c,sampleBitmap(0),b.width()/2f,b.height()/2f,Math.min(b.width(),b.height())*.43f,color);c.restore();}public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(android.graphics.ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}}
 // Geometry matches the simulator's 100-unit media-off.svg.
 private static final class OffGlyph extends android.graphics.drawable.Drawable {
  private final android.graphics.Paint pen=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  private final android.graphics.RectF frame=new android.graphics.RectF(27,25,73,75);
  private final android.graphics.Path triangle=new android.graphics.Path();
  OffGlyph(int color){
   pen.setStyle(android.graphics.Paint.Style.STROKE);pen.setStrokeWidth(3.5f);pen.setColor(color);
   triangle.moveTo(43,37);triangle.lineTo(63,50);triangle.lineTo(43,63);triangle.close();
  }
  public void draw(android.graphics.Canvas canvas){
   android.graphics.Rect box=getBounds();int save=canvas.save();
   canvas.translate(box.left,box.top);canvas.scale(box.width()/100f,box.height()/100f);
   canvas.drawRoundRect(frame,3.5f,3.5f,pen);canvas.drawPath(triangle,pen);canvas.restoreToCount(save);
  }
  public void setAlpha(int alpha){pen.setAlpha(alpha);invalidateSelf();}
  public void setColorFilter(android.graphics.ColorFilter filter){pen.setColorFilter(filter);invalidateSelf();}
  public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
 }
 private static final class MediaButton extends Button {
  private final android.graphics.Paint paint=new android.graphics.Paint(3);private final int color;
  MediaButton(Context c,int color){super(c);this.color=color;}
  @Override protected void onDraw(android.graphics.Canvas canvas){float d=getResources().getDisplayMetrics().density,x=getWidth()/2f,y=getHeight()/2f;paint.setColor(color);paint.setStyle(android.graphics.Paint.Style.FILL);String text=getText().toString();
   if("Ⅱ".equals(text)){sampleDraw(canvas,sampleBitmap(3),x,y,21*d,color);return;}
   if("▶".equals(text)){android.graphics.Path p=new android.graphics.Path();p.moveTo(x-5.5f*d,y-10*d);p.lineTo(x+9*d,y);p.lineTo(x-5.5f*d,y+10*d);p.close();canvas.drawPath(p,paint);return;}
   sampleDraw(canvas,sampleBitmap("⏮".equals(text)?1:2),x,y,20*d,color);
  }
 }
 public void render(String song,String performer,Playback playback){String s=clean(song),a=clean(performer);title.setText(s==null?"타이틀 정보 없음":s);artist.setText(a==null?"아티스트 정보 없음":a);toggle.setText(playback==Playback.PLAYING?"Ⅱ":"▶");toggle.setContentDescription(playback==Playback.PLAYING?"일시정지":playback==Playback.PAUSED?"재생":"재생 상태 확인 중");}
 public interface Actions {
  void openPlayer();
  void skip(boolean forward);
 }
 public void bindActions(final Actions actions) {
  artwork.setContentDescription("현재 미디어 앱 열기");
  artwork.setOnClickListener(new View.OnClickListener(){public void onClick(View v){actions.openPlayer();}});
  previous.setContentDescription("이전 곡");
  next.setContentDescription("다음 곡");
  previous.setOnClickListener(new View.OnClickListener(){public void onClick(View v){actions.skip(false);}});
  next.setOnClickListener(new View.OnClickListener(){public void onClick(View v){actions.skip(true);}});
 }
 public void setAvailable(boolean launch,boolean skip,boolean play){
  artwork.setEnabled(launch);previous.setEnabled(skip);next.setEnabled(skip);toggle.setEnabled(play);
 }
 public void setToggle(final Runnable action,boolean available){toggle.setEnabled(available&&action!=null);toggle.setOnClickListener(action==null?null:new View.OnClickListener(){public void onClick(View v){action.run();}});}
 private long artRevision;
 private String artTitle;
 private android.graphics.Bitmap panelImage;
 private byte[] displayedBytes;
 private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
 private static final java.util.concurrent.ExecutorService decoder = new java.util.concurrent.ThreadPoolExecutor(
     1, 1, 20, java.util.concurrent.TimeUnit.SECONDS, new java.util.concurrent.ArrayBlockingQueue<Runnable>(1),
     new java.util.concurrent.ThreadPoolExecutor.DiscardOldestPolicy());
 private android.graphics.drawable.Drawable emptyArtwork;
 public void track(String song) {
  if (!android.text.TextUtils.equals(artTitle,song)) {resetArtwork();artTitle=song;}
 }
 private void resetArtwork() {
  artRevision++; panelImage=null; displayedBytes=null; artTitle=null; artwork.setBackground(emptyArtwork);
 }
 public void setArtwork(final String song, final byte[] bytes) {
  if (!android.text.TextUtils.equals(song,artTitle) || bytes==null || bytes.length==0 || bytes.length>524288 ||
      java.util.Arrays.equals(displayedBytes,bytes)) return;
  displayedBytes=bytes;
  final long revision=++artRevision;
  decoder.execute(new Runnable(){public void run(){
   android.graphics.BitmapFactory.Options opt=new android.graphics.BitmapFactory.Options();
   opt.inJustDecodeBounds=true;
   android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
   if(opt.outWidth<=0||opt.outHeight<=0||opt.outWidth>4096||opt.outHeight>4096)return;
   opt.inJustDecodeBounds=false; opt.inSampleSize=1;
   while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>640) opt.inSampleSize*=2;
   final android.graphics.Bitmap bitmap=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
   if(bitmap==null)return;
   main.post(new Runnable(){public void run(){
    if(revision!=artRevision)return;
    displayBitmap(bitmap);
   }});
  }});
 }
 public void setPanelArtwork(String song,android.graphics.Bitmap image){
  if(panelImage==image || !android.text.TextUtils.equals(artTitle,song))return;
  // Own the displayed pixels; the stock view may recycle its bitmap on a track change.
  android.graphics.Bitmap copy=image.copy(android.graphics.Bitmap.Config.ARGB_8888,false);
  if(copy==null)return;
  panelImage=image;artRevision++;displayBitmap(copy);
 }
 private void displayBitmap(final android.graphics.Bitmap bitmap){
    android.graphics.drawable.shapes.RoundRectShape shape=new android.graphics.drawable.shapes.RoundRectShape(
     new float[]{12,12,12,12,12,12,12,12},null,null);
    android.graphics.drawable.ShapeDrawable art=new android.graphics.drawable.ShapeDrawable(shape);
    art.setShaderFactory(new android.graphics.drawable.ShapeDrawable.ShaderFactory(){
     public android.graphics.Shader resize(int w,int h){
      android.graphics.BitmapShader shader=new android.graphics.BitmapShader(bitmap,android.graphics.Shader.TileMode.CLAMP,android.graphics.Shader.TileMode.CLAMP);
      float scale=Math.max((float)w/bitmap.getWidth(),(float)h/bitmap.getHeight());
      android.graphics.Matrix m=new android.graphics.Matrix();m.setScale(scale,scale);
      m.postTranslate((w-scale*bitmap.getWidth())/2,(h-scale*bitmap.getHeight())/2);shader.setLocalMatrix(m);return shader;
     }});
    art.getPaint().setFilterBitmap(true);artwork.setBackground(art);
 }
 public void setTimes(long positionMs,long durationMs) {
  elapsed.setText(clock(positionMs));total.setText(clock(durationMs));
  progress.setProgress(durationMs>0 && positionMs>=0?(int)(1000.0*positionMs/durationMs):0);
 }
 private static String clock(long ms) {
  if(ms<0)return "--:--";
  long sec=ms/1000;return String.format(java.util.Locale.US,"%d:%02d",sec/60,sec%60);
 }
 public void clear(){resetArtwork();render(null,null,Playback.UNKNOWN);elapsed.setText("--:--");total.setText("--:--");progress.setProgress(0);toggle.setEnabled(false);}
 private static String clean(String text){if(text==null)return null;String value=text.trim();return value.isEmpty()||value.length()>256?null:value;}
}
