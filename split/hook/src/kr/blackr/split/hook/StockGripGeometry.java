package kr.blackr.split.hook;

/** Match the stock handle's window, shifting the replacement left of the open rail. */
final class StockGripGeometry {
    static boolean atRightEdge(int screenWidth,int screenHeight,int left,int top,int width,int height){
        return width==80 && height==192 && left>=0 && left+width==screenWidth && top>=0 && top+height<=screenHeight;
    }
    private StockGripGeometry() {}
    static int width(boolean railOpen){return railOpen?40:80;}
    static int right(int screenWidth,int stockLeft,int stockWidth,int railWidth){
        return screenWidth-stockLeft-stockWidth+railWidth;
    }
}
