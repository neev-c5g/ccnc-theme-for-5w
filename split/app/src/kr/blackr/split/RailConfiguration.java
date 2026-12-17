package kr.blackr.split;

import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Persist the user's layout independently of a selected seasonal preset. */
final class RailConfiguration {
    static final String[] IDS={"temperature","fan","sync","outlet","auto","ac","heater","front","rear","intake","wheel","air","wam","media","apps","passenger"};
    static final String[] LABELS={"운전석 온도 · 열선 / 통풍","풍량","SYNC · 좌우 온도 동기화","바람 방향","AUTO 단계","A/C","HEAT · 실내 히터","FRONT · 앞유리 김서림 제거","REAR · 뒷유리 열선","내기 순환 / 외기 유입","핸들 열선","공기질 · 공기청정","WAM · 열선 / 통풍","미디어 재생 / 일시정지","Apps","조수석 온도 · 열선 / 통풍"};
    private static final String[] WINTER={"temperature","wheel","heater","fan","front","rear","passenger"};
    private static final String[] SUMMER={"temperature","ac","fan","sync","intake","air","passenger"};
    private RailConfiguration() {}
    static int cost(String id){return "temperature".equals(id)||"passenger".equals(id)?2:1;}
    static String key(SharedPreferences p){return p.getBoolean("rail-covers-footer",true)?"rail-items":"rail-items-compact";}
    static int capacity(SharedPreferences p){return p.getBoolean("rail-covers-footer",true)?10:9;}
    static String[] custom(SharedPreferences p){
        String key=key(p);
        String saved=p.getString(key,null);
        if(saved==null && "rail-items-compact".equals(key))saved=p.getString("rail-items",null);
        if(saved==null){
            ArrayList<String> old=new ArrayList<>(Arrays.asList("temperature","passenger"));
            if(p.getBoolean("wheel-button",true))old.add("wheel");
            return old.toArray(new String[0]);
        }
        ArrayList<String> selected=new ArrayList<>();int used=0;
        for(String id:saved.split(","))if(Arrays.asList(IDS).contains(id)&&!selected.contains(id)&&used+cost(id)<=capacity(p)){selected.add(id);used+=cost(id);}
        return selected.toArray(new String[0]);
    }
    static String[] effective(SharedPreferences p){
        String mode=p.getString("rail-preset","custom");
        if("winter".equals(mode))return fitPreset(WINTER,capacity(p));
        if("summer".equals(mode))return fitPreset(SUMMER,capacity(p));
        return custom(p);
    }
    /** Reserve the two seat controls first, then retain other preset items in order. */
    private static String[] fitPreset(String[] preset,int capacity){
        int remaining=capacity;
        for(String id:preset)if(cost(id)==2)remaining-=2;
        ArrayList<String> result=new ArrayList<>();
        for(String id:preset){
            if(cost(id)==2)result.add(id);
            else if(remaining>0){result.add(id);remaining--;}
        }
        return result.toArray(new String[0]);
    }
    static List<String> customOrder(SharedPreferences p){
        String key=key(p)+"-order";
        String saved=p.getString(key,null);
        if(saved==null && "rail-items-compact-order".equals(key))saved=p.getString("rail-items-order",null);
        ArrayList<String> result=new ArrayList<>();
        if(saved!=null)for(String id:saved.split(","))if(Arrays.asList(IDS).contains(id)&&!result.contains(id))result.add(id);
        if(saved==null)result.addAll(Arrays.asList(custom(p)));
        for(String id:IDS)if(!result.contains(id))result.add(id);
        return result;
    }
    static int seatCycle(SharedPreferences p){
        String mode=p.getString("rail-preset","custom");
        return "winter".equals(mode)?2:"summer".equals(mode)?3:p.getInt("seat-cycle",0);
    }
    static String label(String id){int index=Arrays.asList(IDS).indexOf(id);return index<0?id:LABELS[index];}
    static int used(List<String> ids){int total=0;for(String id:ids)total+=cost(id);return total;}
}
