package kr.blackr.split.stock;

import android.os.Bundle;

/** "일정" page: this month's calendar, then the day's events (swipe sideways), as the stock widget. */
public final class StockCalendarWidgetService extends StockCardService {
    @Override protected String kind(){return "calendar";}
    @Override protected StockCard card(Bundle data,long ageMs){return StockCards.calendar(data,ageMs);}
    @Override protected long refreshEveryMs(){return 600000;}
    @Override protected int screens(Bundle data){return 2;}
    @Override protected android.graphics.Bitmap art(Bundle data,int fg,int muted,int screen){
        if(screen==1){
            StockCard c=StockCards.calendar(data,-1);
            java.util.ArrayList<String[]> items=new java.util.ArrayList<String[]>();
            for(String[] row:c.rows)items.add(new String[]{row[0],row[1]});
            return StockArt.rows(items,"오늘 일정이 없어요","휴대폰 일정이 연동되면\n여기에 표시돼요.",fg,muted,ACCENT);
        }
        return StockArt.month(fg,muted,ACCENT,0);
    }
    @Override protected String artTitle(Bundle data,StockCard c,int screen){
        if(screen==1){String today=StockCards.s(data,"todayStr1");return today.isEmpty()?"오늘 일정":today;}
        return "일정";
    }
}
