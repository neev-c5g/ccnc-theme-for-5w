package android.view;
import android.content.Context;
import java.util.ArrayList;
public class ViewGroup extends View {
 public static class LayoutParams { public LayoutParams(int w,int h){} }
 private final ArrayList<View> children=new ArrayList<View>();
 public ViewGroup(Context c){super(c);} public void addView(View v,LayoutParams p){children.add(v);v.parent=this;}
 public void removeView(View v){children.remove(v);v.parent=null;} public void removeAllViews(){for(View v:children)v.parent=null;children.clear();}
 public View getChildAt(int i){return children.get(i);} public int getChildCount(){return children.size();}
}
