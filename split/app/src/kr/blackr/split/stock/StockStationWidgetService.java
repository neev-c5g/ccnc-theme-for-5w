package kr.blackr.split.stock;

import android.graphics.Bitmap;
import android.os.Bundle;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * "충전소": near / favourite / on-route EV stations as the stock page gets them from the navi
 * (AIDL_COMMON_GET_EV_JSONDATA, copied by the split process every 15 s). One list per screen.
 */
/** Station list helpers; the page itself is part of 주행 가능 거리 (StockEvWidgetService). */
public final class StockStationWidgetService extends StockCardService {
    private static final String[][] LISTS={{"Near_Station","가까운 충전소"},{"Fav_Station","즐겨 찾는 충전소"},{"Waypt_Station","경로상 충전소"}};
    @Override protected String kind(){return "ev_station";}
    @Override protected StockCard card(Bundle data,long ageMs){StockCard c=new StockCard();c.title="충전소";c.empty="내비에서 충전소 정보를 받는 중이에요.";return c;}
    /** Near and favourite always; on-route only while it has stations. */
    @Override protected int screens(Bundle data){return list(data,2).isEmpty()?2:3;}
    @Override protected String artTitle(Bundle data,StockCard c,int screen){return LISTS[Math.min(screen,2)][1];}
    @Override protected Bitmap art(Bundle data,int fg,int muted,int screen){
        int which=Math.min(screen,2);
        List<String[]> rows=new ArrayList<String[]>();
        for(JSONObject s:list(data,which))rows.add(new String[]{name(s),detail(s)});
        String emptyText=which==1?"내비에서 충전소를 즐겨찾기하면\n여기에 보여요.":which==2?"경로에 충전소가 없어요.":"주변에 충전소 정보가 없어요.";
        return StockArt.rows(rows,"충전소가 없어요",emptyText,fg,muted,ACCENT);
    }
    static List<JSONObject> list(Bundle data,int which){
        List<JSONObject> out=new ArrayList<JSONObject>();
        String json=StockCards.s(data,"json");if(json.isEmpty())return out;
        try{
            JSONObject root=new JSONObject(json),group=root.optJSONObject(LISTS[which][0]);
            JSONArray a=group==null?null:group.optJSONArray("EV_Station_Info");
            if(a!=null)for(int i=0;i<a.length();i++){JSONObject s=a.optJSONObject(i);if(s!=null)out.add(s);}
        }catch(org.json.JSONException ignored){}
        return out;
    }
    static String name(JSONObject s){
        String n=s.optString("St_Name","").trim();if(n.isEmpty())n=s.optString("St_Brand","충전소");
        return n;
    }
    /** "1.2 km · 급속 1/2 · 완속 0/3": distance, then free/total per charger type that exists. */
    static String detail(JSONObject s){
        StringBuilder b=new StringBuilder();
        String d=s.optString("St_Dist_Remain","").trim();
        if(!d.isEmpty()){b.append(d);String u=s.optString("St_Dist_Unit","").trim();b.append(u.equals("1")||u.equalsIgnoreCase("mile")?" mi":u.isEmpty()||u.matches("\\d+")?" km":" "+u);}
        add(b,"초급속",s.optInt("St_AvailableCnt_HDC",0),s.optInt("St_TotalCnt_HDC",0));
        add(b,"급속",s.optInt("St_AvailableCnt_DC",0),s.optInt("St_TotalCnt_DC",0));
        add(b,"완속",s.optInt("St_AvailableCnt_AC",0),s.optInt("St_TotalCnt_AC",0));
        if(b.length()==0)b.append(s.optString("St_Addr",""));
        return b.toString();
    }
    private static void add(StringBuilder b,String label,int free,int total){
        if(total<=0)return;if(b.length()>0)b.append("  ·  ");b.append(label).append(' ').append(free).append('/').append(total);
    }
}
