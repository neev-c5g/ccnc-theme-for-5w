package dev.neev.ccnc_media;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;

/** Five-column picker shared by the navigation and split window owners. */
public final class AppSlotSheet {
 // Send the framework parcelable class name across processes, retaining its callback binder.
 public static android.os.ResultReceiver remoteReceiver(android.os.ResultReceiver receiver) {
  android.os.Parcel parcel=android.os.Parcel.obtain();
  try {
   receiver.writeToParcel(parcel,0);
   parcel.setDataPosition(0);
   return android.os.ResultReceiver.CREATOR.createFromParcel(parcel);
  } finally {parcel.recycle();}
 }
 public interface Listener { void finished(int index); }
 public static Dialog show(final Context context, View anchor, boolean light, String heading,
         final ArrayList<String> labels, final ArrayList<String> keys, final Listener listener) {
  final Dialog dialog=new Dialog(context);
  dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  Typeface stock;
  try{stock=Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf");}catch(RuntimeException ignored){stock=Typeface.DEFAULT;}
  final Typeface font=stock;

  final int foreground=0xfff5f6f4;
  final int surface=light?0xff45545f:0xff202a32;
  final int buttonColor=0xff50616d;
  final LinearLayout content=new LinearLayout(context);
  content.setOrientation(LinearLayout.VERTICAL);
  content.setPadding(32,24,32,24);
  android.graphics.drawable.GradientDrawable background=new android.graphics.drawable.GradientDrawable();
  background.setColor(surface);
  background.setCornerRadius(20);
  content.setBackground(background);

  LinearLayout header=new LinearLayout(context);
  header.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=new TextView(context);
  title.setText(heading);
  title.setTextColor(foreground);
  title.setTextSize(24);
  title.setTypeface(font);
  header.addView(title,new LinearLayout.LayoutParams(0,64,1));
  TextView close=new TextView(context);
  close.setText("닫기");
  close.setTextColor(foreground);
  close.setTextSize(16);
  close.setTypeface(font);
  close.setGravity(Gravity.CENTER);
  android.graphics.drawable.GradientDrawable closeBackground=new android.graphics.drawable.GradientDrawable();
  closeBackground.setColor(buttonColor);
  closeBackground.setCornerRadius(10);
  close.setBackground(closeBackground);
  header.addView(close,new LinearLayout.LayoutParams(96,48));
  content.addView(header);
  View separator=new View(context);
  separator.setBackgroundColor(0x6694a3aa);
  content.addView(separator,new LinearLayout.LayoutParams(-1,1));

  final GridView grid=new GridView(context);
  grid.setNumColumns(5);
  grid.setGravity(Gravity.CENTER);
  grid.setPadding(0,12,0,0);
  grid.setVerticalSpacing(4);
  grid.setAdapter(new BaseAdapter(){
   public int getCount(){return labels.size();}
   public Object getItem(int n){return labels.get(n);}
   public long getItemId(int n){return n;}
   public View getView(int n,View old,ViewGroup parent){

    LinearLayout box=new LinearLayout(context);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setGravity(Gravity.CENTER);
    box.setPadding(4,6,4,6);
    ImageView image=new ImageView(context);
    try {
     String key=keys.get(n);
     android.content.ComponentName component=android.content.ComponentName.unflattenFromString(key);
     image.setImageDrawable(component==null?context.getPackageManager().getApplicationIcon(key):context.getPackageManager().getActivityIcon(component));
    }catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
    image.setScaleType(ImageView.ScaleType.FIT_CENTER);
    box.addView(image,new LinearLayout.LayoutParams(64,64));
    TextView text=new TextView(context);
    text.setTextColor(foreground);
    text.setTextSize(14);
    text.setTypeface(font);
    text.setGravity(Gravity.CENTER);
    text.setText(labels.get(n));
    text.setMaxLines(2);
    text.setEllipsize(android.text.TextUtils.TruncateAt.END);
    box.addView(text,new LinearLayout.LayoutParams(-1,44));
    box.setMinimumHeight(120);
    return box;
   }
  });
  content.addView(grid,new LinearLayout.LayoutParams(-1,labels.size()>5?260:136));

  final int[] selection={-1};
  close.setOnClickListener(v->dialog.dismiss());
  grid.setOnItemClickListener((parent,v,index,id)->{selection[0]=index;dialog.dismiss();});
  dialog.setContentView(content);
  dialog.setCanceledOnTouchOutside(true);
  dialog.setOnDismissListener(ignored->listener.finished(selection[0]));
  Window window=dialog.getWindow();
  WindowManager.LayoutParams lp=window.getAttributes();
  android.util.DisplayMetrics screen=new android.util.DisplayMetrics();
  ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(screen);
  lp.width=Math.min(screen.widthPixels-48,920);
  lp.height=WindowManager.LayoutParams.WRAP_CONTENT;
  lp.gravity=Gravity.CENTER;
  if(anchor!=null){
   if(anchor.getWindowToken()==null)throw new IllegalStateException("Panel detached");
   lp.token=anchor.getWindowToken();
   lp.type=WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG;
   lp.flags|=WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
  }
  window.setBackgroundDrawableResource(android.R.color.transparent);
  window.setAttributes(lp);
  dialog.show();
  return dialog;
 }
 private AppSlotSheet(){}
}
