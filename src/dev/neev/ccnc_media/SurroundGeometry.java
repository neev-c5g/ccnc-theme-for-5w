package dev.neev.ccnc_media;

/** Screen coordinates for an already selected surround-view panel. */
final class SurroundGeometry {
    final int x, y, width, height;
    private SurroundGeometry(int x, int y, int width, int height) {
        this.x=x; this.y=y; this.width=width; this.height=height;
    }
    static SurroundGeometry create(int displayWidth, int displayHeight,
            int left, int top, int right, int bottom) {
        if (displayWidth<=0 || displayHeight<=0 || left<0 || top<0 || right<=left || bottom<=top
                || right>displayWidth || bottom>displayHeight) return null;
        return new SurroundGeometry(left,top,right-left,bottom-top);
    }
}
