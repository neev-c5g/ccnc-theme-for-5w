package android.content;
import android.os.Bundle;
public class Intent {private final String action;private String pkg;private final Bundle extras=new Bundle();public Intent(String a){action=a;}public String getAction(){return action;}public Bundle getExtras(){return extras;}public Intent setPackage(String p){pkg=p;return this;}public String getPackage(){return pkg;} public Intent put(String k,Object v){extras.put(k,v);return this;}}
