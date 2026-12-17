package kr.blackr.split.climate;

/** Image-mask helpers for keeping the visible icon centred over its level bar. */
final class RailIconOptics {
    static int sharpenAlpha(int alpha, boolean wheel) {
        if (alpha<=0) return 0;
        return Math.min(255,Math.round(alpha*(wheel?1.8f:1.35f)));
    }
    static float horizontalOffset(int[] pixels,int width,int height,float targetWidth) {
        if(pixels==null||width<=0||height<=0||pixels.length<width*height)return 0;
        long sum=0,weighted=0;
        for(int y=0;y<height;y++)for(int x=0;x<width;x++){
            int alpha=pixels[y*width+x]>>>24;
            sum+=alpha;weighted+=(long)alpha*x;
        }
        if(sum==0)return 0;
        float centre=(float)weighted/sum+.5f;
        return (width/2f-centre)*targetWidth/width;
    }
    private RailIconOptics(){}
}
