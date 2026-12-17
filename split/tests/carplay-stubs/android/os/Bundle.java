package android.os;
import java.util.HashMap;
public class Bundle { private final HashMap<String,Object> m=new HashMap<String,Object>(); public boolean containsKey(String s){return m.containsKey(s);} public Object get(String s){return m.get(s);} public void put(String k,Object v){m.put(k,v);} }
