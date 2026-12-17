package kr.blackr.split.hook;

import kr.blackr.split.climate.ClimateCard;

/** Carries one close generation across the animator and its fallback callback. */
final class ClimatePopupFinish implements Runnable {
    private final StockPanelEntry owner;
    private final ClimateCard card;
    private final long token;
    ClimatePopupFinish(StockPanelEntry owner,ClimateCard card,long token){this.owner=owner;this.card=card;this.token=token;}
    @Override public void run(){owner.finishClimatePopup(card,token);}
}
