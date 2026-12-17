package kr.blackr.split.hook;
import kr.blackr.split.climate.ClimateCard;
import kr.blackr.split.core.ClimatePanelOwnership;
/** Test-only owner for the production close runnable. */
public final class StockPanelEntry {
    final ClimatePanelOwnership ownership=new ClimatePanelOwnership();
    long request;
    long now;
    ClimateCard current;
    int cleaned;
    void finishClimatePopup(ClimateCard card,long token){
        if(request!=0 || !ownership.finishClose(token,now))return;
        if(card==current)cleaned++;
    }
}
