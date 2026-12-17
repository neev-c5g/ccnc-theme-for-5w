package kr.blackr.split.stock;

import android.os.Bundle;

/** "날씨" page: now and the next hours, then the week (swipe sideways), as the stock widget. */
public final class StockWeatherWidgetService extends StockCardService {
    @Override protected String kind(){return "weather";}
    @Override protected StockCard card(Bundle data,long ageMs){return StockCards.weather(data,ageMs);}
    @Override protected int screens(Bundle data){return StockCards.list(StockCards.weatherInfo(data),"mReadAndSaveForecastWeatherInfoList").isEmpty()?1:2;}
    @Override protected android.graphics.Bitmap art(Bundle data,int fg,int muted,int screen){
        return screen==1?StockArt.week(data,fg,muted,ACCENT):StockArt.weather(data,fg,muted);
    }
    @Override protected String artTitle(Bundle data,StockCard c,int screen){
        if(screen==1)return "주간 날씨";
        String place=StockCards.s(data,"locationTitle");if(place.isEmpty())place=StockCards.s(StockCards.weatherInfo(data),"currentLocTitle");
        return place.isEmpty()?"날씨":"날씨 · "+place;
    }
}
