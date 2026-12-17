package kr.blackr.split.stock;

import android.os.Bundle;
import java.util.ArrayList;

/** "스포츠" page: games of the favourite teams (or the off-season notice), then how to choose teams. */
public final class StockSportsWidgetService extends StockCardService {
    @Override protected String kind(){return "sports";}
    @Override protected StockCard card(Bundle data,long ageMs){return StockCards.sports(data,ageMs);}
    @Override protected int screens(Bundle data){return 2;}
    @Override protected android.graphics.Bitmap art(Bundle data,int fg,int muted,int screen){
        if(screen==1)return StockArt.rows(new ArrayList<String[]>(),"관심 팀 설정","블루링크 스포츠에서 관심 팀을 고르면\n경기 결과를 여기서 볼 수 있어요.",fg,muted,ACCENT);
        ArrayList<String[]> games=new ArrayList<String[]>();
        for(Bundle g:StockCards.list(data,"sportsInfoDataArray")){
            String home=StockCards.s(g,"homeScore"),away=StockCards.s(g,"awayScore");
            String teams=StockCards.s(g,"homeTeamName")+" vs "+StockCards.s(g,"awayTeamName");
            String score=home.isEmpty()&&away.isEmpty()?StockCards.s(g,"gameTime"):home+" : "+away;
            String league=StockCards.s(g,"leagueName"),inning=StockCards.s(g,"inning");
            games.add(new String[]{teams+"   "+score,(league+(inning.isEmpty()?"":" · "+inning)).trim()});
        }
        return StockArt.rows(games,"경기가 없습니다","지금은 관심 팀의 비시즌이에요.",fg,muted,ACCENT);
    }
    @Override protected String artTitle(Bundle data,StockCard c,int screen){return "스포츠";}
}
