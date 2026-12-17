package kr.blackr.split.addons;
import android.content.Context; import android.widget.FrameLayout;
public class AddonSession {
 public interface Listener {void onStatus(String value);}
 public AddonSession(Context c,AddonDiscovery.Addon a,FrameLayout h,Listener l){}
 public void setTheme(int t){} public void setPanelColor(int c){} public void setStyle(String s){} public void start(){} public void close(){}
}
