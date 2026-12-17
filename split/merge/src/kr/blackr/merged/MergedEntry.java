package kr.blackr.merged;

import dalvik.system.DexClassLoader;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.ModContext;
import hmgapi.hook.ModEntry;
import java.io.File;

/**
 * One mod for the ccNC theme and the split screen (사용자 2026-12-16): the theme's own entry runs as before, and
 * the split's hooks load from split.jar in the same mod folder through a loader of their own, so classes the two
 * share by name (AppSlotSheet, UiStyle) never clash. A failure in one half never stops the other.
 */
public final class MergedEntry extends ModEntry {
    private final ModEntry theme;
    private ModEntry split;
    private boolean splitTried;

    public MergedEntry(){
        ModEntry t=null;
        try{t=(ModEntry)Class.forName("dev.neev.ccnc_media.UniversalEntry").newInstance();}
        catch(Throwable failure){android.util.Log.e("CcncMerged","theme entry unavailable: "+failure);}
        theme=t;
    }
    private ModEntry split(ModContext mod,LoadedApp app){
        if(splitTried)return split;
        splitTried=true;
        try{
            File jar=new File(mod.dir,"split.jar");
            File cache=app==null?new File("/data/hmgapi/dalvik-cache/"+mod.id+"-split")
                    :new File(app.context.getDir("hmgapi-dex",0),mod.id+"-split");
            if(!cache.isDirectory())cache.mkdirs();
            ClassLoader parent=MergedEntry.class.getClassLoader().getParent();
            DexClassLoader loader=new DexClassLoader(jar.getPath(),cache.getPath(),null,parent);
            split=(ModEntry)loader.loadClass("kr.blackr.split.hook.StockPanelEntry").newInstance();
            android.util.Log.i("CcncMerged","split hooks loaded");
        }catch(Throwable failure){android.util.Log.e("CcncMerged","split hooks unavailable: "+failure);split=null;}
        return split;
    }
    @Override public void zygoteInit(ModContext mod) throws Throwable {
        if(theme!=null)try{theme.zygoteInit(mod);}catch(Throwable t){android.util.Log.e("CcncMerged","theme zygoteInit: "+t);}
        ModEntry s=split(mod,null);
        if(s!=null)try{s.zygoteInit(mod);}catch(Throwable t){android.util.Log.e("CcncMerged","split zygoteInit: "+t);}
    }
    @Override public void appLoaded(ModContext mod,LoadedApp app) throws Throwable {
        if(theme!=null)try{theme.appLoaded(mod,app);}catch(Throwable t){android.util.Log.e("CcncMerged","theme appLoaded: "+t);}
        ModEntry s=split(mod,app);
        if(s!=null)try{s.appLoaded(mod,app);}catch(Throwable t){android.util.Log.e("CcncMerged","split appLoaded: "+t);}
    }
    @Override public void onSettingsChanged(ModContext mod) throws Throwable {
        if(theme!=null)try{theme.onSettingsChanged(mod);}catch(Throwable t){android.util.Log.e("CcncMerged","theme settings: "+t);}
        if(split!=null)try{split.onSettingsChanged(mod);}catch(Throwable t){android.util.Log.e("CcncMerged","split settings: "+t);}
    }
    @Override public void onEnabled(ModContext mod,boolean enabled) throws Throwable {
        if(theme!=null)try{theme.onEnabled(mod,enabled);}catch(Throwable t){android.util.Log.e("CcncMerged","theme enabled: "+t);}
        if(split!=null)try{split.onEnabled(mod,enabled);}catch(Throwable t){android.util.Log.e("CcncMerged","split enabled: "+t);}
    }
}
