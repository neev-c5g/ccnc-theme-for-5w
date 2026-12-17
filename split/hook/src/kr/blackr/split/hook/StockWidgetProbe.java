package kr.blackr.split.hook;

import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;

/**
 * Diagnosis only (2026-12-16, the user "로그로 확인해"): which calls feed the stock power-use, EV
 * station and digital-frame pages. Logs HEVManager and navi-service calls and the frame's picture
 * files, each line only when its value changes. Remove once the custom pages read these directly.
 * Split screen process, tag CustomSplitProbe.
 */
final class StockWidgetProbe {
    private static boolean installed;
    private static final Map<String,String> last=new HashMap<String,String>();
    private StockWidgetProbe(){}

    static void install(ClassLoader loader){
        if(installed||loader==null)return;installed=true;
        all(loader,"com.hkmc.hev.HEVManager","hev");
        // navi: station JSON confirmed (transaction 28); StockExtraFeed now borrows that connection.
        try{
            MethodHook file=new MethodHook(){@Override protected void beforeHookedMethod(Param p){
                try{if(p.args!=null&&p.args.length>0&&p.args[0]!=null&&frameCaller())log("file "+p.method.getName(),String.valueOf(p.args[0]),"");}catch(RuntimeException | LinkageError ignored){}
            }};
            Bridge.hookMethod(android.graphics.BitmapFactory.class.getDeclaredMethod("decodeFile",String.class,android.graphics.BitmapFactory.Options.class),file);
            Bridge.hookMethod(java.io.FileOutputStream.class.getDeclaredConstructor(java.io.File.class,boolean.class),file);
            MethodHook bytes=new MethodHook(){@Override protected void afterHookedMethod(Param p){
                try{if(frameCaller()&&p.args!=null&&p.args[0] instanceof byte[])log("decodeByteArray","len="+((byte[])p.args[0]).length,String.valueOf(p.getResult()));}catch(RuntimeException | LinkageError ignored){}
            }};
            Bridge.hookMethod(android.graphics.BitmapFactory.class.getDeclaredMethod("decodeByteArray",byte[].class,int.class,int.class,android.graphics.BitmapFactory.Options.class),bytes);
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitProbe","file probe: "+failure);}
    }
    private static boolean frameCaller(){
        for(StackTraceElement e:new Throwable().getStackTrace()){String c=e.getClassName();if(c.contains("digitalframe")||c.contains("DigitalFrame"))return true;}
        return false;
    }
    private static void all(ClassLoader loader,String name,final String tag){
        try{
            Class<?> c=Class.forName(name,false,loader);int n=0;
            for(final Method m:c.getDeclaredMethods()){
                if(Modifier.isAbstract(m.getModifiers())||m.getName().startsWith("set")||m.getName().startsWith("req"))continue;
                Bridge.hookMethod(m,new MethodHook(){@Override protected void afterHookedMethod(Param p){
                    try{StringBuilder a=new StringBuilder();if(p.args!=null)for(Object o:p.args)a.append(show(o)).append(',');
                        log(tag+" "+m.getName(),a.toString(),show(p.getResult()));}catch(RuntimeException | LinkageError ignored){}
                }});n++;
            }
            android.util.Log.i("CustomSplitProbe",tag+" hooks="+n);
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitProbe",tag+" unavailable: "+failure);}
    }
    private static String show(Object o){
        if(o==null)return "null";
        if(o instanceof int[])return java.util.Arrays.toString((int[])o);
        if(o instanceof byte[])return "bytes"+((byte[])o).length;
        if(o instanceof Object[])return java.util.Arrays.deepToString((Object[])o);
        String s=String.valueOf(o);return s.length()>1500?s.substring(0,1500)+"…":s;
    }
    private static synchronized void log(String what,String args,String result){
        String key=what+"("+args+")";
        if(result.equals(last.get(key)))return;
        last.put(key,result);
        String line=key+" -> "+result;
        for(int i=0;i<line.length();i+=900)android.util.Log.i("CustomSplitProbe",line.substring(i,Math.min(line.length(),i+900)));
    }
}
