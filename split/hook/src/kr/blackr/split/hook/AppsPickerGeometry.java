package kr.blackr.split.hook;

/** A window is presented only after its layout matches the full display. */
final class AppsPickerGeometry {
    enum Action { ADJUST, WAIT, ACCEPT, REJECT }
    static final int MAX_CORRECTIONS=3;
    static final long RETRY_MS=200;

    static boolean correctionAvailable(int attempts,long previousAt,long now){
        return attempts<MAX_CORRECTIONS && (attempts==0 || (now>=previousAt && now-previousAt>=RETRY_MS));
    }

    static Action next(int screenWidth, int screenHeight, int width, int height,
                       int left, int top, boolean adjusted, boolean timely) {
        if (!timely) return Action.REJECT;
        if (screenWidth<=48 || screenHeight<=0 || width<=0 || height<=0) return Action.WAIT;
        int expectedWidth=Math.min(screenWidth-48,920);
        if (width!=expectedWidth) return Action.WAIT;
        int dx=(screenWidth-width)/2-left;
        int dy=(screenHeight-height)/2-top;
        if (Math.abs(dx)<=1 && Math.abs(dy)<=1) return Action.ACCEPT;
        return adjusted ? Action.WAIT : Action.ADJUST;
    }

    static Action nextFullscreen(int screenWidth,int screenHeight,
                                 int frameWidth,int frameHeight,int frameLeft,int frameTop,
                                 int contentWidth,int contentHeight,int contentLeft,int contentTop,
                                 boolean adjusted,boolean timely) {
        if (!timely) return Action.REJECT;
        if (screenWidth<=48 || screenHeight<=0 || frameWidth<=0 || frameHeight<=0
                || contentWidth<=0 || contentHeight<=0) return Action.WAIT;
        // ccNC card: min(w-48,920), centred. Pleos sheet: min(w-48,900), bottom-centred (car 2026-12-16: the
        // 900-wide sheet never matched 920, so the split host gave up and the drawer fell back under the split panel).
        boolean ccnc=contentWidth==Math.min(screenWidth-48,920), pleos=contentWidth==Math.min(screenWidth-48,900);
        if (frameWidth!=screenWidth || frameHeight!=screenHeight || !(ccnc||pleos)) return Action.WAIT;
        if (Math.abs(frameLeft)>1 || Math.abs(frameTop)>1)
            return adjusted ? Action.WAIT : Action.ADJUST;
        int dx=(screenWidth-contentWidth)/2-contentLeft;
        int centred=(screenHeight-contentHeight)/2-contentTop;
        int bottom=screenHeight-contentHeight-contentTop;
        // The Pleos sheet slides up from below; any point of that slide is its own place.
        boolean vertical=Math.abs(centred)<=1 || (pleos && bottom<=1);
        return Math.abs(dx)<=1 && vertical ? Action.ACCEPT : Action.WAIT;
    }
    private AppsPickerGeometry() {}
}
