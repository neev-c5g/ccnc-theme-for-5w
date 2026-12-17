package android.view;
import android.content.Context;
public class View {
  private Object tag; ViewGroup parent; private float y; private int height=500;
  public View(Context c){} public Object getTag(){return tag;} public void setTag(Object value){tag=value;}
  public Object getParent(){return parent;} public int getHeight(){return height;}
  public void setTranslationY(float value){y=value;} public float getTranslationY(){return y;}
  public Animator animate(){return new Animator();}
  public class Animator { public void cancel(){} public Animator translationY(float value){y=value;return this;} public Animator setDuration(long value){return this;} public void start(){} }
}
