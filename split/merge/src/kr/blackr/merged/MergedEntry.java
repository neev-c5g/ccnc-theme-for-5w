package kr.blackr.merged;

import dalvik.system.DexClassLoader;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.ModContext;
import hmgapi.hook.ModEntry;
import java.io.File;

/**
 * One mod for everything (2026-12-17, all-in-one): the ccNC theme's own entry runs as before, and each other part
 * loads from its own jar in the mod folder through a loader of its own, so classes that share a name never clash
 * and a failure in one part never stops the others.
 *   split.jar     - split screen widgets (kr.blackr.split.hook.StockPanelEntry)
 *   mutepause.jar - CarPlay pause on mute, the code of neev-carplay-mute-pause 1.1.3 as it ran on the car
 *   warmer.jar    - CarPlay WARMER popup, the code of neev-warmer-mapless-research 1.0.1 as it ran on the car
 * The last two can be switched off in the mod's settings (mute_pause_enabled, warmer_popup_enabled).
 */
public final class MergedEntry extends ModEntry {
    private static final String[][] PARTS={
        {"split","split.jar","kr.blackr.split.hook.StockPanelEntry",null},
        {"mutepause","mutepause.jar","kr.ioniq5.mutepause.MutePause","mute_pause_enabled"},
        {"warmer","warmer.jar","kr.ioniq5.warmerhook.WarmerHook","warmer_popup_enabled"}};
    private final ModEntry theme;
    private final ModEntry[] parts=new ModEntry[PARTS.length];
    private final boolean[] tried=new boolean[PARTS.length];

    public MergedEntry(){
        ModEntry t=null;
        try{t=(ModEntry)Class.forName("dev.neev.ccnc_media.UniversalEntry").newInstance();}
        catch(Throwable failure){android.util.Log.e("CcncMerged","theme entry unavailable: "+failure);}
        theme=t;
    }
    private ModEntry part(int i,ModContext mod,LoadedApp app){
        if(tried[i])return parts[i];
        tried[i]=true;
        String name=PARTS[i][0];
        try{
            if(PARTS[i][3]!=null && !mod.settingBoolean(PARTS[i][3],true)){android.util.Log.i("CcncMerged",name+" switched off in settings");return null;}
            File jar=new File(mod.dir,PARTS[i][1]);
            if(!jar.isFile()){android.util.Log.w("CcncMerged",name+" jar missing");return null;}
            File cache=app==null?new File("/data/hmgapi/dalvik-cache/"+mod.id+"-"+name)
                    :new File(app.context.getDir("hmgapi-dex",0),mod.id+"-"+name);
            if(!cache.isDirectory())cache.mkdirs();
            ClassLoader parent=MergedEntry.class.getClassLoader().getParent();
            DexClassLoader loader=new DexClassLoader(jar.getPath(),cache.getPath(),null,parent);
            parts[i]=(ModEntry)loader.loadClass(PARTS[i][2]).newInstance();
            android.util.Log.i("CcncMerged",name+" hooks loaded");
        }catch(Throwable failure){android.util.Log.e("CcncMerged",name+" hooks unavailable: "+failure);parts[i]=null;}
        return parts[i];
    }
    @Override public void zygoteInit(ModContext mod) throws Throwable {
        if(theme!=null)try{theme.zygoteInit(mod);}catch(Throwable t){android.util.Log.e("CcncMerged","theme zygoteInit: "+t);}
        for(int i=0;i<PARTS.length;i++){
            ModEntry e=part(i,mod,null);
            if(e!=null)try{e.zygoteInit(mod);}catch(Throwable t){android.util.Log.e("CcncMerged",PARTS[i][0]+" zygoteInit: "+t);}
        }
    }
    @Override public void appLoaded(ModContext mod,LoadedApp app) throws Throwable {
        if(theme!=null)try{theme.appLoaded(mod,app);}catch(Throwable t){android.util.Log.e("CcncMerged","theme appLoaded: "+t);}
        for(int i=0;i<PARTS.length;i++){
            ModEntry e=part(i,mod,app);
            if(e!=null)try{e.appLoaded(mod,app);}catch(Throwable t){android.util.Log.e("CcncMerged",PARTS[i][0]+" appLoaded: "+t);}
        }
    }
    @Override public void onSettingsChanged(ModContext mod) throws Throwable {
        if(theme!=null)try{theme.onSettingsChanged(mod);}catch(Throwable t){android.util.Log.e("CcncMerged","theme settings: "+t);}
        for(int i=0;i<PARTS.length;i++)if(parts[i]!=null)try{parts[i].onSettingsChanged(mod);}catch(Throwable t){android.util.Log.e("CcncMerged",PARTS[i][0]+" settings: "+t);}
    }
    @Override public void onEnabled(ModContext mod,boolean enabled) throws Throwable {
        if(theme!=null)try{theme.onEnabled(mod,enabled);}catch(Throwable t){android.util.Log.e("CcncMerged","theme enabled: "+t);}
        for(int i=0;i<PARTS.length;i++)if(parts[i]!=null)try{parts[i].onEnabled(mod,enabled);}catch(Throwable t){android.util.Log.e("CcncMerged",PARTS[i][0]+" enabled: "+t);}
    }
}
