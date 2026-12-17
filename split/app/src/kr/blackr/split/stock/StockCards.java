package kr.blackr.split.stock;

import android.os.Bundle;
import android.os.Parcelable;
import java.util.ArrayList;

/**
 * Stock split data → page contents. Field names are those of com.hkmc.splitaidl.*SplitStatus
 * (firmware V039). Values not yet seen in the car are shown as they come.
 */
public final class StockCards {
    private StockCards(){}

    static Bundle first(Bundle b,String list){ArrayList<Bundle> l=list(b,list);return l.isEmpty()?null:l.get(0);}
    static ArrayList<Bundle> list(Bundle b,String key){
        ArrayList<Bundle> out=new ArrayList<Bundle>();
        if(b==null)return out;
        ArrayList<Parcelable> raw=b.getParcelableArrayList(key);
        if(raw!=null)for(Parcelable p:raw)if(p instanceof Bundle)out.add((Bundle)p);
        return out;
    }
    static String s(Bundle b,String key){if(b==null)return "";Object v=b.get(key);return v==null?"":String.valueOf(v).trim();}
    /** The car sends the range unit as a number (0 seen on 2026-12-16 = km). */
    static String rangeUnit(String raw){if(raw.isEmpty()||"0".equals(raw))return "km";if("1".equals(raw))return "mi";return raw.matches("\\d+")?"km":raw;}
    static String round(double v){return String.valueOf(Math.round(v));}
    /** the user 2026-12-16: no "방금 받음" on the pages; only a real update time ("… 기준") is shown. */
    static String age(long ms){return "";}
    /** Air quality step (1 good … 4 very bad) as the stock weather widget labels it; other values as numbers. */
    static String air(int level){switch(level){case 1:return "좋음";case 2:return "보통";case 3:return "나쁨";case 4:return "매우 나쁨";default:return "";}}

    /**
     * WeatherSplitStatus.mReadAndSaveWeatherInfoMainList holds ReadAndSaveWeatherInfoList objects, each with
     * mReadAndSaveWeatherInfoList of ReadAndSaveWeatherInfo (current place first), as the stock view reads it.
     */
    public static Bundle weatherInfo(Bundle d){
        Bundle main=first(d,"mReadAndSaveWeatherInfoMainList");
        if(main!=null && !main.containsKey("mReadAndSavePresentWeatherInfoList")){Bundle inner=first(main,"mReadAndSaveWeatherInfoList");if(inner!=null)main=inner;}
        return main;
    }
    public static Bundle weatherNow(Bundle d){return first(weatherInfo(d),"mReadAndSavePresentWeatherInfoList");}
    public static Bundle weatherToday(Bundle d){return first(weatherInfo(d),"mReadAndSaveForecastWeatherInfoList");}
    public static StockCard weather(Bundle d,long ageMs){
        StockCard c=new StockCard();c.title="날씨";
        Bundle main=weatherInfo(d);
        Bundle now=first(main,"mReadAndSavePresentWeatherInfoList");
        Bundle today=first(main,"mReadAndSaveForecastWeatherInfoList");
        String place=s(d,"locationTitle");if(place.isEmpty())place=s(main,"currentLocTitle");
        if(now!=null && now.containsKey("value")){c.big=round(now.getDouble("value"));c.bigUnit=now.getInt("unit",0)==1?"°F":"°C";}
        c.sub=s(d,"weatherTitle");
        if(!place.isEmpty())c.row("위치",place);
        if(today!=null && today.containsKey("valueMaxTemp"))c.row("최고 / 최저",round(today.getDouble("valueMaxTemp"))+"° / "+round(today.getDouble("valueMinTemp",0))+"°");
        if(now!=null){
            if(now.containsKey("rainfallProbability")&&now.getDouble("rainfallProbability")<=100)c.row("강수 확률",round(now.getDouble("rainfallProbability"))+"%");
            if(now.getInt("humidity",0)>0&&now.getInt("humidity",0)<=100)c.row("습도",now.getInt("humidity")+"%");
            String dust=air(now.getInt("findDust",0)),fine=air(now.getInt("ultrafineParticle",0));
            if(!dust.isEmpty()||!fine.isEmpty())c.row("미세 / 초미세먼지",(dust.isEmpty()?"-":dust)+" / "+(fine.isEmpty()?"-":fine));
            if(now.containsKey("windspeed")&&now.getDouble("windspeed")>0&&now.getDouble("windspeed")<999)c.row("바람",String.format(java.util.Locale.KOREA,"%.1f m/s",now.getDouble("windspeed")));
        }
        String updated=s(d,"updatedTime");
        c.footer=updated.isEmpty()?age(ageMs):updated+" 기준";
        c.empty="블루링크 날씨 정보를 아직 받지 못했어요.";
        return c;
    }
    public static StockCard calendar(Bundle d,long ageMs){
        StockCard c=new StockCard();c.title="일정";
        c.big=s(d,"todayStr1");c.sub=s(d,"todayStr2");
        for(Bundle e:list(d,"events")){
            if(e.containsKey("enableEvent")&&!e.getBoolean("enableEvent"))continue;
            String when=s(e,"start"),title=s(e,"title"),where=s(e,"location");
            c.row(title.isEmpty()?where:title,when);
        }
        int more=d==null?0:d.getInt("moreCount",0);
        c.footer=more>0?"외 "+more+"개 일정":age(ageMs);
        c.empty="연동된 일정이 없어요.";
        return c;
    }
    public static StockCard driveMode(Bundle d,long ageMs){
        StockCard c=new StockCard();c.title="주행 모드";
        c.big=s(d,"mModeTitle");if(c.big.isEmpty())c.big=s(d,"mModeType");
        c.sub=s(d,"mGuideText");
        for(Bundle o:list(d,"nCustomViewOptName"))c.row(s(o,"value"),"");
        c.footer=age(ageMs);
        return c;
    }
    public static StockCard ev(Bundle d,long ageMs){
        StockCard c=new StockCard();c.title="주행 가능 거리";
        c.big=s(d,"mRangeValueLayout");c.bigUnit=rangeUnit(s(d,"mRangeUnitsLayout"));
        if(c.big.isEmpty()){c.big=s(d,"mDistance");c.bigUnit="";}
        if(d!=null && d.getInt("mEnergyInfoBatteryValue",-1)>=0)c.row("배터리",d.getInt("mEnergyInfoBatteryValue")+"%");
        if(d!=null && d.getInt("mIsCharging",0)==1)c.row("충전","충전 중");
        if(d!=null && d.getInt("mLowSocAlert",0)!=0)c.sub="배터리가 부족해요. 충전소를 찾아보세요.";
        String station=s(d,"mStationDetails");if(!station.isEmpty())c.row("가까운 충전소",station);
        c.footer=age(ageMs);
        return c;
    }
    public static StockCard seat(Bundle d,long ageMs){
        StockCard c=new StockCard();c.title="시트 위치";
        int p=d==null?0:d.getInt("mSeatPosition",0);
        if(p>0){c.big=String.valueOf(p);c.bigUnit="번";c.sub="운전자 위치 기억 "+p+"번";}
        c.footer=age(ageMs);
        c.empty="저장한 시트 위치를 아직 받지 못했어요.";
        return c;
    }
    public static StockCard sports(Bundle d,long ageMs){
        StockCard c=new StockCard();c.title="스포츠";
        ArrayList<Bundle> games=list(d,"sportsInfoDataArray");
        if(!games.isEmpty()){
            Bundle g=games.get(0);
            String home=s(g,"homeScore"),away=s(g,"awayScore");
            c.big=home.isEmpty()&&away.isEmpty()?s(g,"gameTime"):home+" : "+away;
            c.sub=s(g,"homeTeamName")+" vs "+s(g,"awayTeamName");
            String inning=s(g,"inning");if(!inning.isEmpty())c.sub+=" · "+inning;
            for(int i=1;i<games.size();i++){Bundle x=games.get(i);String h=s(x,"homeScore"),a=s(x,"awayScore");
                c.row(s(x,"homeTeamName")+" vs "+s(x,"awayTeamName"),h.isEmpty()&&a.isEmpty()?s(x,"gameTime"):h+" : "+a);}
            c.footer=s(g,"leagueName");
        }
        if(c.footer.isEmpty())c.footer=age(ageMs);
        c.empty="관심 팀 경기 정보가 없어요.";
        return c;
    }
}
