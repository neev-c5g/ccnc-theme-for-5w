package android.graphics.drawable; public class GradientDrawable extends Drawable {public int color;public float radius;public void setColor(int c){color=c;} public void setCornerRadius(float r){radius=r;}     public void setStroke(int width,int color){}
    public enum Orientation{TOP_BOTTOM,LEFT_RIGHT}
    public void setOrientation(Orientation o){}
    public void setColors(int[] c){if(c!=null&&c.length>0)color=c[0];}
}
