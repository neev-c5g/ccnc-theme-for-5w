package kr.blackr.split.stock;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import java.util.Locale;

/** "전력 소비량": where the power goes right now (kW and share), as the stock page shows it. */
public final class StockPowerWidgetService extends StockCardService {
    private static final String[][] PARTS={{"motor","구동"},{"climate","공조"},{"other","전장품"},{"battery","배터리 관리"}};
    private static final int[] COLORS={0xff2f9bff,0xff3593c3,0xfff0b429,0xffb07cff};
    @Override protected String kind(){return "power";}
    @Override protected StockCard card(Bundle data,long ageMs){StockCard c=new StockCard();c.title="전력 소비량";c.empty="차에서 전력 정보를 받는 중이에요.";return c;}
    @Override protected long refreshEveryMs(){return 0;}
    @Override protected String artTitle(Bundle data,StockCard c,int screen){return "전력 소비량";}
    @Override protected Bitmap art(Bundle d,int fg,int muted,int screen){
        if(d==null)return null;
        int W=StockArt.W,H=StockArt.H;
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        double total=0;double[] v=new double[4];
        for(int i=0;i<4;i++){v[i]=Math.max(0,d.getDouble(PARTS[i][0],0));total+=v[i];}
        Paint big=text(fg,64,true),unit=text(muted,26,false),label=text(fg,26,true),val=text(muted,24,false);
        String sum=String.format(Locale.US,"%.2f",total);
        c.drawText(sum,0,70,big);c.drawText(" kW 사용 중",big.measureText(sum),70,unit);
        // One stacked bar: the share of each part.
        RectF bar=new RectF(0,100,W,130);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor((muted&0x00ffffff)|0x33000000);c.drawRoundRect(bar,15,15,p);
        if(total>0){
            c.save();android.graphics.Path clip=new android.graphics.Path();clip.addRoundRect(bar,15,15,android.graphics.Path.Direction.CW);c.clipPath(clip);
            float x=0;for(int i=0;i<4;i++){float w=(float)(W*v[i]/total);p.setColor(COLORS[i]);c.drawRect(x,bar.top,x+w,bar.bottom,p);x+=w;}
            c.restore();
        }
        float rowH=(H-160)/4f;
        for(int i=0;i<4;i++){
            float y=160+rowH*i+rowH/2;
            p.setColor(COLORS[i]);c.drawCircle(12,y-9,10,p);
            c.drawText(PARTS[i][1],36,y,label);
            String kw=String.format(Locale.US,"%.2f kW",v[i]);
            String pct=total>0?Math.round(v[i]*100/total)+"%":"0%";
            Paint r=text(fg,26,true);r.setTextAlign(Paint.Align.RIGHT);c.drawText(pct,W,y,r);
            Paint k=text(muted,24,false);k.setTextAlign(Paint.Align.RIGHT);c.drawText(kw,W-r.measureText("100%")-24,y,k);
        }
        return b;
    }
    private static Paint text(int color,float size,boolean bold){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);p.setTextSize(size);
        p.setTypeface(Typeface.create("devicedefault",bold?Typeface.BOLD:Typeface.NORMAL));return p;
    }
}
