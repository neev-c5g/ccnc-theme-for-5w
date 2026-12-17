package kr.blackr.split.stock;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

/**
 * Drawn stock pages (the user 2026-12-16: "이미지도 막 넣고 … 이상하게 보이잖아"). Weather, range and calendar
 * are drawn as one picture so they read like the stock widgets instead of a text list.
 * Values of 9999 are the car's "no value".
 */
final class StockArt {
    static final int W=560,H=440;
    private StockArt(){}

    static boolean valid(double v){return v>-100 && v<999;}
    private static Paint paint(int color,float size,boolean bold){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);p.setTextSize(size);
        if(bold)p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));return p;
    }
    private static int alpha(int color,int a){return (color&0x00ffffff)|(a<<24);}

    // ---- weather ----
    enum Sky{SUN,MOON,PARTLY,CLOUD,RAIN,SNOW}
    static Sky sky(double rain,double snow,boolean night,double temp){
        if(valid(snow)&&snow>0)return Sky.SNOW;
        if(valid(rain)&&rain>=60)return valid(temp)&&temp<=0?Sky.SNOW:Sky.RAIN;
        if(valid(rain)&&rain>=40)return Sky.CLOUD;
        if(valid(rain)&&rain>=20)return Sky.PARTLY;
        return night?Sky.MOON:Sky.SUN;
    }
    static String skyText(Sky s){
        switch(s){case SUN:return "맑음";case MOON:return "맑은 밤";case PARTLY:return "구름 조금";case CLOUD:return "흐림";case RAIN:return "비";default:return "눈";}
    }
    static void glyph(Canvas c,Sky s,float cx,float cy,float r,int fg){
        Paint sun=paint(0xffffc44d,0,false),cloud=paint(alpha(fg,0xf0),0,false),drop=paint(0xff5cb8ff,0,false);
        drop.setStrokeWidth(r*.09f);drop.setStrokeCap(Paint.Cap.ROUND);
        if(s==Sky.SUN){
            c.drawCircle(cx,cy,r*.42f,sun);
            sun.setStrokeWidth(r*.08f);sun.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<8;i++){double a=Math.PI/4*i;c.drawLine(cx+(float)Math.cos(a)*r*.58f,cy+(float)Math.sin(a)*r*.58f,cx+(float)Math.cos(a)*r*.8f,cy+(float)Math.sin(a)*r*.8f,sun);}
            return;
        }
        if(s==Sky.MOON){
            Paint moon=paint(0xffffe08a,0,false);c.drawCircle(cx,cy,r*.5f,moon);
            Paint cut=paint(0xff000000,0,false);cut.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
            c.drawCircle(cx+r*.24f,cy-r*.18f,r*.42f,cut);return;
        }
        if(s==Sky.PARTLY)c.drawCircle(cx+r*.22f,cy-r*.22f,r*.36f,sun);
        float by=cy+(s==Sky.PARTLY?r*.1f:0);
        RectF base=new RectF(cx-r*.7f,by-r*.05f,cx+r*.7f,by+r*.32f);
        c.drawRoundRect(base,r*.18f,r*.18f,cloud);
        c.drawCircle(cx-r*.28f,by,r*.3f,cloud);c.drawCircle(cx+r*.12f,by-r*.14f,r*.4f,cloud);
        if(s==Sky.RAIN)for(int i=0;i<3;i++){float x=cx-r*.36f+i*r*.36f;c.drawLine(x,by+r*.48f,x-r*.1f,by+r*.72f,drop);}
        if(s==Sky.SNOW){Paint flake=paint(0xffdff3ff,0,false);for(int i=0;i<3;i++)c.drawCircle(cx-r*.36f+i*r*.36f,by+r*.6f,r*.07f,flake);}
    }
    static String day(String time){
        if(time==null||time.length()<8)return "";
        try{
            Calendar k=Calendar.getInstance();
            k.set(Integer.parseInt(time.substring(0,4)),Integer.parseInt(time.substring(4,6))-1,Integer.parseInt(time.substring(6,8)));
            Calendar now=Calendar.getInstance();
            if(k.get(Calendar.YEAR)==now.get(Calendar.YEAR)&&k.get(Calendar.DAY_OF_YEAR)==now.get(Calendar.DAY_OF_YEAR))return "오늘";
            return "일월화수목금토".substring(k.get(Calendar.DAY_OF_WEEK)-1,k.get(Calendar.DAY_OF_WEEK));
        }catch(RuntimeException e){return "";}
    }
    static Bitmap weather(Bundle d,int fg,int muted){
        Bundle main=StockCards.weatherInfo(d),now=StockCards.weatherNow(d);
        if(now==null||!valid(now.getDouble("value",9999)))return null;
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        double temp=now.getDouble("value"),rain=now.getDouble("rainfallProbability",9999),snow=now.getDouble("snowfallAmount",9999);
        boolean night=now.getInt("dayNight",0)==1&&isNightHour();
        Sky s=sky(rain,snow,night,temp);
        glyph(c,s,100,96,92,fg);
        Paint big=paint(fg,104,true);c.drawText(Math.round(temp)+"°",220,130,big);
        Paint sub=paint(muted,26,false);
        ArrayList<Bundle> days=StockCards.list(main,"mReadAndSaveForecastWeatherInfoList");
        String range="";
        if(!days.isEmpty()&&valid(days.get(0).getDouble("valueMaxTemp",9999)))
            range="최고 "+Math.round(days.get(0).getDouble("valueMaxTemp"))+"°  최저 "+Math.round(days.get(0).getDouble("valueMinTemp"))+"°";
        c.drawText(skyText(s),224,170,paint(fg,28,true));
        if(!range.isEmpty())c.drawText(range,224,206,sub);
        // chips
        ArrayList<String> chips=new ArrayList<String>();
        if(valid(rain)&&rain<=100)chips.add("강수 "+Math.round(rain)+"%");
        int hum=now.getInt("humidity",9999);if(hum>0&&hum<=100)chips.add("습도 "+hum+"%");
        String dust=StockCards.air(now.getInt("findDust",0));if(!dust.isEmpty())chips.add("미세먼지 "+dust);
        float x=20;Paint chipBg=paint(alpha(fg,0x1f),0,false),chipText=paint(fg,22,false);
        for(String chip:chips){float w=chipText.measureText(chip)+32;if(x+w>W-10)break;c.drawRoundRect(new RectF(x,232,x+w,276),22,22,chipBg);c.drawText(chip,x+16,262,chipText);x+=w+12;}
        // next hours (the present list carries 0, 3, 6 … hours ahead)
        ArrayList<Bundle> hours=StockCards.list(main,"mReadAndSavePresentWeatherInfoList");
        int n=Math.min(5,hours.size());
        if(n>1){
            float cw=(W-20f)/n;Paint label=paint(muted,22,false),hi=paint(fg,26,true);
            label.setTextAlign(Paint.Align.CENTER);hi.setTextAlign(Paint.Align.CENTER);
            c.drawLine(20,296,W-20,296,paint(alpha(fg,0x30),0,false));
            int base=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            for(int i=0;i<n;i++){
                Bundle h=hours.get(i);float cx=10+cw*i+cw/2;int ahead=h.getInt("indexTime",i*3);
                int hour=(base+ahead)%24;
                c.drawText(ahead==0?"지금":(hour<12?"오전 ":"오후 ")+(hour%12==0?12:hour%12)+"시",cx,330,label);
                double t=h.getDouble("value",9999);
                glyph(c,sky(h.getDouble("rainfallProbability",9999),h.getDouble("snowfallAmount",9999),hour>=18||hour<6,t),cx,368,26,fg);
                if(valid(t))c.drawText(Math.round(t)+"°",cx,424,hi);
            }
        }
        return b;
    }
    /** Second weather screen: the week, one row a day with the temperature span as a bar. */
    static Bitmap week(Bundle d,int fg,int muted,int accent){
        ArrayList<Bundle> days=StockCards.list(StockCards.weatherInfo(d),"mReadAndSaveForecastWeatherInfoList");
        if(days.isEmpty())return null;
        int n=Math.min(7,days.size());
        double lo=99,hi=-99;
        for(int i=0;i<n;i++){Bundle f=days.get(i);double a=f.getDouble("valueMinTemp",9999),z=f.getDouble("valueMaxTemp",9999);if(valid(a))lo=Math.min(lo,a);if(valid(z))hi=Math.max(hi,z);}
        if(hi<lo){lo=0;hi=1;}
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        float rh=H/(float)n;Paint label=paint(fg,26,true),pct=paint(0xff5cb8ff,22,false),num=paint(muted,24,false),numHi=paint(fg,24,true);
        numHi.setTextAlign(Paint.Align.RIGHT);
        Paint track=paint(alpha(fg,0x22),0,false),bar=paint(accent,0,false);
        for(int i=0;i<n;i++){
            Bundle f=days.get(i);float cy=rh*i+rh/2;
            c.drawText(day(f.getString("weatherTime")),12,cy+9,label);
            double rain=f.getDouble("rainfallproability",9999),a=f.getDouble("valueMinTemp",9999),z=f.getDouble("valueMaxTemp",9999);
            glyph(c,sky(rain,9999,false,z),112,cy,rh*.42f,fg);
            if(valid(rain)&&rain>=20)c.drawText(Math.round(rain)+"%",150,cy+8,pct);
            if(valid(a)&&valid(z)){
                c.drawText(Math.round(a)+"°",214,cy+8,num);
                float x0=270,x1=W-80;c.drawRoundRect(new RectF(x0,cy-5,x1,cy+5),5,5,track);
                float s0=(float)(x0+(x1-x0)*(a-lo)/(hi-lo)),s1=(float)(x0+(x1-x0)*(z-lo)/(hi-lo));
                c.drawRoundRect(new RectF(s0,cy-5,Math.max(s0+10,s1),cy+5),5,5,bar);
                c.drawText(Math.round(z)+"°",W-12,cy+8,numHi);
            }
        }
        return b;
    }
    /** A list screen: rows of (left, right) text, or a centred message when empty. */
    static Bitmap rows(java.util.List<String[]> items,String emptyTitle,String emptyText,int fg,int muted,int accent){
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        if(items.isEmpty()){
            Paint t=paint(fg,32,true),m=paint(muted,24,false);t.setTextAlign(Paint.Align.CENTER);m.setTextAlign(Paint.Align.CENTER);
            c.drawCircle(W/2f,H/2f-70,46,paint(alpha(accent,0x33),0,false));
            Paint i=paint(accent,48,true);i.setTextAlign(Paint.Align.CENTER);c.drawText("i",W/2f,H/2f-54,i);
            c.drawText(emptyTitle,W/2f,H/2f+20,t);
            float y=H/2f+60;for(String line:emptyText.split("\n")){c.drawText(line,W/2f,y,m);y+=34;}
            return b;
        }
        int n=Math.min(5,items.size());float rh=Math.min(84,H/(float)n);
        Paint left=paint(fg,26,true),right=paint(muted,22,false),dot=paint(accent,0,false),line=paint(alpha(fg,0x22),0,false);
        for(int k=0;k<n;k++){
            String[] it=items.get(k);float top=rh*k;
            c.drawRoundRect(new RectF(0,top+14,8,top+rh-14),4,4,dot);
            c.drawText(fit(it[0],left,W-30),24,top+rh/2-(it[1].isEmpty()?-9:4),left);
            if(!it[1].isEmpty())c.drawText(fit(it[1],right,W-30),24,top+rh/2+26,right);
            if(k<n-1)c.drawLine(24,top+rh,W,top+rh,line);
        }
        return b;
    }
    static String fit(String text,Paint p,float width){
        if(p.measureText(text)<=width)return text;
        String t=text;while(t.length()>1&&p.measureText(t+"…")>width)t=t.substring(0,t.length()-1);return t+"…";
    }
    private static boolean isNightHour(){int h=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);return h>=18||h<6;}

    // ---- range ----
    static Bitmap range(Bundle d,int fg,int muted,int accent){
        String value=StockCards.s(d,"mRangeValueLayout");String unit=StockCards.rangeUnit(StockCards.s(d,"mRangeUnitsLayout"));
        if(value.isEmpty()){value=StockCards.s(d,"mDistance");unit="";}
        if(value.isEmpty())return null;
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        int battery=d==null?-1:d.getInt("mEnergyInfoBatteryValue",-1);
        boolean charging=d!=null&&d.getInt("mIsCharging",0)==1,low=d!=null&&d.getInt("mLowSocAlert",0)!=0;
        // road gauge
        Paint track=paint(alpha(fg,0x26),0,false);track.setStyle(Paint.Style.STROKE);track.setStrokeWidth(26);track.setStrokeCap(Paint.Cap.ROUND);
        RectF arc=new RectF(W/2f-190,40,W/2f+190,420);
        c.drawArc(arc,150,240,false,track);
        int level=battery>=0&&battery<=100?battery:-1;
        if(level>=0){Paint fill=paint(low||level<=15?0xffe5534b:accent,0,false);fill.setStyle(Paint.Style.STROKE);fill.setStrokeWidth(26);fill.setStrokeCap(Paint.Cap.ROUND);c.drawArc(arc,150,240*level/100f,false,fill);}
        Paint big=paint(fg,112,true);big.setTextAlign(Paint.Align.CENTER);c.drawText(value,W/2f,236,big);
        Paint u=paint(muted,32,false);u.setTextAlign(Paint.Align.CENTER);c.drawText(unit.isEmpty()?"주행 가능":"주행 가능 "+unit,W/2f,284,u);
        // battery pill
        float bx=W/2f-60,by=318;Paint outline=paint(fg,0,false);outline.setStyle(Paint.Style.STROKE);outline.setStrokeWidth(4);
        c.drawRoundRect(new RectF(bx,by,bx+100,by+44),10,10,outline);c.drawRect(bx+102,by+14,bx+110,by+30,paint(fg,0,false));
        if(level>=0)c.drawRoundRect(new RectF(bx+6,by+6,bx+6+88*level/100f,by+38),6,6,paint(low||level<=15?0xffe5534b:accent,0,false));
        Paint t=paint(fg,26,true);c.drawText(level>=0?level+"%":(charging?"충전 중":""),bx+124,by+32,t);
        if(charging&&level>=0){Paint bolt=paint(0xffffc44d,0,false);Path p=new Path();float zx=bx+50,zy=by+4;p.moveTo(zx+6,zy);p.lineTo(zx-10,zy+22);p.lineTo(zx+2,zy+22);p.lineTo(zx-6,zy+36);p.lineTo(zx+12,zy+14);p.lineTo(zx,zy+14);p.close();c.drawPath(p,bolt);}
        if(low){Paint warn=paint(0xffe5534b,24,true);warn.setTextAlign(Paint.Align.CENTER);c.drawText("배터리가 부족해요",W/2f,412,warn);}
        return b;
    }

    // ---- calendar ----
    static Bitmap month(int fg,int muted,int accent,int events){
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        Calendar now=Calendar.getInstance();int today=now.get(Calendar.DAY_OF_MONTH);
        Calendar k=(Calendar)now.clone();k.set(Calendar.DAY_OF_MONTH,1);
        int start=k.get(Calendar.DAY_OF_WEEK)-1,days=k.getActualMaximum(Calendar.DAY_OF_MONTH);
        Paint head=paint(fg,34,true);c.drawText(String.format(Locale.KOREA,"%d년 %d월",now.get(Calendar.YEAR),now.get(Calendar.MONTH)+1),16,40,head);
        int rows=(start+days+6)/7;float top=64,cw=W/7f,rh=Math.min(58,(H-top-30)/(rows+1f));
        String names="일월화수목금토";
        for(int i=0;i<7;i++){Paint p=paint(i==0?0xffe5534b:i==6?0xff5cb8ff:muted,22,false);p.setTextAlign(Paint.Align.CENTER);c.drawText(names.substring(i,i+1),cw*i+cw/2,top+rh*.6f,p);}
        for(int dday=1;dday<=days;dday++){
            int cell=start+dday-1,col=cell%7,row=cell/7;float cx=cw*col+cw/2,cy=top+rh*(row+1)+rh*.5f;
            if(dday==today){c.drawCircle(cx,cy,rh*.42f,paint(accent,0,false));}
            Paint p=paint(dday==today?0xffffffff:col==0?0xffe5534b:col==6?0xff5cb8ff:fg,26,dday==today);p.setTextAlign(Paint.Align.CENTER);
            c.drawText(String.valueOf(dday),cx,cy+9,p);
        }
        return b;
    }
}
