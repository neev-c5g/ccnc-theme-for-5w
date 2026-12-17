package kr.blackr.split.media;
import android.content.Context;import android.view.View;
public class MediaCard extends View {
 public final boolean light;public final int color;public boolean off;
 public MediaCard(Context c,boolean light,int color){super(c);this.light=light;this.color=color;}
 public void setSourceMode(int mode,boolean off){this.off=off;}
}
