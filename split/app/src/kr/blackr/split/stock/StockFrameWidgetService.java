package kr.blackr.split.stock;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Bundle;
import java.io.File;
import java.util.List;

/** "디지털 액자": the Bluelink pictures the stock frame shows, one per screen, changing every 10 s. */
public final class StockFrameWidgetService extends StockCardService {
    static final long SLIDE_MS=10000;
    @Override protected String kind(){return "frame";}
    @Override protected StockCard card(Bundle data,long ageMs){
        StockCard c=new StockCard();c.title="디지털 액자";
        c.empty="휴대폰의 마이현대 앱에서 이미지 업로드 후 디지털 액자 설정에서 업데이트 하십시오.";
        return c;
    }
    @Override protected int screens(Bundle data){return Math.max(1,StockFrameStore.pictures(this).size());}
    @Override protected long refreshEveryMs(){return 0;}
    private final Runnable slide=new Runnable(){public void run(){if(subscribed()&&StockFrameStore.pictures(StockFrameWidgetService.this).size()>1)step(1);ui.postDelayed(this,SLIDE_MS);}};
    @Override protected void onStartFeed(){super.onStartFeed();ui.removeCallbacks(slide);ui.postDelayed(slide,SLIDE_MS);}
    @Override protected void onStopFeed(){ui.removeCallbacks(slide);super.onStopFeed();}
    /** the user 2026-12-16: the picture fills the whole page, no title; tap left / right half for the previous / next. */
    @Override protected android.widget.RemoteViews render(){
        int layout=id("widget_frame","layout"),image=id("fr_image","id"),prev=id("fr_prev","id"),next=id("fr_next","id"),empty=id("fr_empty","id");
        if(layout==0||image==0||prev==0||next==0||empty==0)return super.render();
        List<File> pics=StockFrameStore.pictures(this);
        android.widget.RemoteViews v=new android.widget.RemoteViews(getPackageName(),layout);
        if(pics.isEmpty()){
            v.setViewVisibility(image,android.view.View.GONE);v.setViewVisibility(empty,android.view.View.VISIBLE);
            // 2026-12-17: the stock wording, on the panel's own colours (it was grey on black in every style).
            v.setTextViewText(empty,"휴대폰의 마이현대 앱에서 이미지 업로드 후\n디지털 액자 설정에서 업데이트 하십시오.");
            int root=id("fr_root","id");
            if(root!=0)v.setInt(root,"setBackgroundColor",palette.background);
            v.setTextColor(empty,palette.foreground);
            return v;
        }
        Bitmap pic=picture(pics.get(screen()%pics.size()));
        if(pic==null)return null;
        v.setImageViewBitmap(image,pic);
        v.setOnClickPendingIntent(prev,move(-1));v.setOnClickPendingIntent(next,move(1));
        return v;
    }
    /** Page-sized centre crop in RGB_565 (about 0.6 MB, under the binder limit). */
    private static Bitmap picture(File f){
        Bitmap src=BitmapFactory.decodeFile(f.getPath());
        if(src==null)return null;
        int W=560,H=552;
        Bitmap out=Bitmap.createBitmap(W,H,Bitmap.Config.RGB_565);
        float scale=Math.max(W/(float)src.getWidth(),H/(float)src.getHeight());
        int sw=Math.round(W/scale),sh=Math.round(H/scale);
        int sx=(src.getWidth()-sw)/2,sy=(src.getHeight()-sh)/2;
        new Canvas(out).drawBitmap(src,new Rect(sx,sy,sx+sw,sy+sh),new Rect(0,0,W,H),new Paint(Paint.FILTER_BITMAP_FLAG));
        src.recycle();
        return out;
    }
    @Override protected String artTitle(Bundle data,StockCard c,int screen){return "디지털 액자";}
}
