package kr.blackr.split.stock;

import android.os.Bundle;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

/**
 * "주행 가능 거리" as one widget with the stations, like the stock one (the user 2026-12-16): range gauge, then
 * 가까운 충전소, 즐겨 찾는 충전소, and 경로상 충전소 while the route has some. Stations come from the navi
 * (kind "ev_station", StockExtraFeed).
 */
public final class StockEvWidgetService extends StockCardService {
    private static final String[] TITLES={"가까운 충전소","즐겨 찾는 충전소","경로상 충전소"};
    private final StockStatusStore.Listener stations=new StockStatusStore.Listener(){public void changed(String k){if("ev_station".equals(k))refresh();}};
    @Override protected String kind(){return "ev";}
    @Override protected void onStartFeed(){super.onStartFeed();StockStatusStore.listen(stations);}
    @Override protected void onStopFeed(){StockStatusStore.unlisten(stations);super.onStopFeed();}
    @Override protected StockCard card(Bundle data,long ageMs){return StockCards.ev(data,ageMs);}
    @Override protected int screens(Bundle data){return StockStationWidgetService.list(StockStatusStore.get("ev_station"),2).isEmpty()?3:4;}
    @Override protected android.graphics.Bitmap art(Bundle data,int fg,int muted,int screen){
        if(screen>=1){
            int which=Math.min(screen-1,2);
            List<String[]> rows=new ArrayList<String[]>();
            for(JSONObject s:StockStationWidgetService.list(StockStatusStore.get("ev_station"),which))rows.add(new String[]{StockStationWidgetService.name(s),StockStationWidgetService.detail(s)});
            String empty=which==1?"내비에서 충전소를 즐겨찾기하면\n여기에 보여요.":which==2?"경로에 충전소가 없어요.":"주변 충전소 정보를 받는 중이에요.";
            return StockArt.rows(rows,"충전소가 없어요",empty,fg,muted,ACCENT);
        }
        return StockArt.range(data,fg,muted,ACCENT);
    }
    @Override protected String artTitle(Bundle data,StockCard c,int screen){return screen>=1?TITLES[Math.min(screen-1,2)]:"주행 가능 거리";}
}
