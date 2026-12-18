package android.content;
import java.util.HashMap;
/** Map-backed stand-in: the editor writes straight through. */
public class SharedPreferences {
    public final HashMap<String,Object> values=new HashMap<String,Object>();
    public String getString(String k,String d){Object v=values.get(k);return v instanceof String?(String)v:d;}
    public int getInt(String k,int d){Object v=values.get(k);return v instanceof Integer?(Integer)v:d;}
    public boolean getBoolean(String k,boolean d){Object v=values.get(k);return v instanceof Boolean?(Boolean)v:d;}
    public Editor edit(){return new Editor();}
    public class Editor {
        public Editor putString(String k,String v){values.put(k,v);return this;}
        public Editor putInt(String k,int v){values.put(k,v);return this;}
        public boolean commit(){return true;}
    }
}
