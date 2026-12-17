package dev.neev.ccnc_media;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ResultReceiver;
import android.os.SystemClock;
import java.util.ArrayList;

/** The split process presents the picker. Only the navigation owner handles selections. */
final class AppSlotSplitPicker {
 static void open(final Activity owner,boolean light,String heading,ArrayList<String> labels,
         ArrayList<String> keys,final AppSlotSheet.Listener listener,final Runnable local) {
  Handler ui=new Handler(Looper.getMainLooper());
  long deadline=SystemClock.elapsedRealtime()+1800;
  final boolean[] finished={false}, shown={false};
  Runnable fallback=()->{if(!finished[0]&&!shown[0]){finished[0]=true;android.util.Log.i("CcncAppsPicker","split picker unavailable; using navigation window");local.run();}};
  ResultReceiver reply=new ResultReceiver(ui){
   @Override protected void onReceiveResult(int code,Bundle data){
    if(finished[0])return;
    if(code==1){shown[0]=true;ui.removeCallbacks(fallback);android.util.Log.i("CcncAppsPicker","split picker displayed");return;}
    if(code==0){fallback.run();return;}
    finished[0]=true;ui.removeCallbacks(fallback);
    if(code==2&&data!=null)listener.finished(data.getInt("index",-1));
   }
  };
  Bundle request=new Bundle();
  request.putParcelable("reply",AppSlotSheet.remoteReceiver(reply));request.putLong("deadline",deadline);
  request.putBoolean("light",light);request.putString("heading",heading);
  request.putStringArrayList("labels",labels);request.putStringArrayList("keys",keys);
  ui.postDelayed(fallback,2000);
  new Thread(()->{
   try{
    Bundle state=owner.getContentResolver().call(Uri.parse("content://kr.blackr.customsplit.config"),"apps_picker_host",null,null);
    ResultReceiver host=state==null?null:(ResultReceiver)state.getParcelable("host");
    if(host!=null&&SystemClock.elapsedRealtime()<deadline){host.send(1,request);return;}
   }catch(RuntimeException failure){android.util.Log.w("CcncAppsPicker","split picker lookup failed",failure);}
   ui.post(fallback);
  },"ccnc-apps-picker").start();
 }
 private AppSlotSplitPicker(){}
}
