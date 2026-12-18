package kr.blackr.split;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemClock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** Configuration for the system panel, plus a close request from an enabled add-on. */
public final class PanelConfigProvider extends ContentProvider {
    public static final String AUTHORITY = "kr.blackr.customsplit.config";
    public static final Uri URI = Uri.parse("content://" + AUTHORITY);
    private static final Uri CLIMATE_COMMAND_URI = Uri.withAppendedPath(URI, "climate-command");
    private static final Uri CLIMATE_HOST_URI = Uri.withAppendedPath(URI, "climate-host");
    private static final Uri CLIMATE_PANEL_URI = Uri.withAppendedPath(URI, "climate-panel");
    private static long railAt;
    /** The restyled voice overlay is on screen (heartbeat from the voice recognition process). */
    private static volatile boolean voiceOverlay;
    private static volatile long voiceOverlayAt;
    static boolean voiceOverlayShowing(){return voiceOverlay&&SystemClock.elapsedRealtime()-voiceOverlayAt<3000;}
    private static int railWidth;
    private static boolean railShown;
    private static long closeAt, themeBarAt, themePreparingAt, themeVisibleAt;
    private static final kr.blackr.split.core.PhoneBridgeState phoneBridge=new kr.blackr.split.core.PhoneBridgeState();
    private static final kr.blackr.split.core.ClimateBridgeState climateBridge=new kr.blackr.split.core.ClimateBridgeState();
    private static android.os.ResultReceiver pickerHost;
    private static long pickerHostAt;
    private static android.os.ResultReceiver airNoticeHost;
    private static long airNoticeHostAt;
    @Override public boolean onCreate() { return true; }
    /**
     * Pleos is the default look (the user 2026-12-16). Once per install of this rule the stored style is set to
     * Pleos, so a car left on ccNC moves over; after that the user's own choice stays.
     */
    private static volatile boolean pleosDefaultChecked;
    /** Separate looks for the app drawer and the voice recognition screen: "ccnc" or "pleos". */
    static final String DRAWER_STYLE="drawer-style",VOICE_STYLE="voice-style";
    static void defaultPleosOnce(SharedPreferences prefs){
        if(pleosDefaultChecked)return;
        pleosDefaultChecked=true;
        SharedPreferences.Editor e=prefs.edit();boolean dirty=false;
        if(!prefs.getBoolean("ui-style-pleos-default",false)){
            // First install (2026-12-17, the user's own setup as the default): ccNC widgets and voice screen, Pleos app
            // drawer, the split panel on, heat / vent shown as a split widget. An existing install keeps what it has.
            e.putString("ui-style","ccnc").putBoolean("ui-style-pleos-default",true);
            if(!prefs.contains(VOICE_STYLE))e.putString(VOICE_STYLE,"ccnc");
            if(!prefs.contains(DRAWER_STYLE))e.putString(DRAWER_STYLE,"pleos");
            if(!prefs.contains("panel-active"))e.putBoolean("panel-active",true);
            if(!prefs.contains("climate-display"))e.putString("climate-display","split");
            if(!prefs.contains("climate-page"))e.putBoolean("climate-page",true);
            dirty=true;
            android.util.Log.i("CustomSplitUi","first install defaults set");
        }
        // App drawer and voice recognition have their own style now (the user 2026-12-16); both start from the shared one.
        String base=prefs.getBoolean("ui-style-pleos-default",false)?prefs.getString("ui-style","pleos"):"pleos";
        if(!prefs.contains(DRAWER_STYLE) && !dirty){e.putString(DRAWER_STYLE,base);dirty=true;}
        if(!prefs.contains(VOICE_STYLE) && !dirty){e.putString(VOICE_STYLE,base);dirty=true;}
        if(dirty)e.commit();
    }
    @Override public Bundle call(String method, String arg, Bundle extras) {
        int caller = Binder.getCallingUid();
        SharedPreferences prefs = getContext().getSharedPreferences("split-widgets", 0);
        defaultPleosOnce(prefs);
        Bundle btNotice=BluetoothNoticeProviderBridge.call(this,method,arg,extras);
        if(btNotice!=null)return btNotice;
        if ("air_notice_register".equals(method)) {
            if(caller!=Process.SYSTEM_UID)throw new SecurityException("split only");
            synchronized(PanelConfigProvider.class){
                airNoticeHost=extras==null?null:(android.os.ResultReceiver)extras.getParcelable("host");
                airNoticeHostAt=SystemClock.elapsedRealtime();
            }
            return new Bundle();
        }
        if ("air_notice_host".equals(method)) {
            try {
                if(getContext().getPackageManager().getApplicationInfo("com.mnsoft.navi",0).uid!=caller)
                    throw new SecurityException("navigation only");
            }catch(PackageManager.NameNotFoundException missing){return new Bundle();}
            Bundle out=new Bundle();long now=SystemClock.elapsedRealtime();
            synchronized(PanelConfigProvider.class){
                if(prefs.getBoolean("panel-active",false)&&airNoticeHost!=null&&now>=airNoticeHostAt&&now-airNoticeHostAt<=2500)
                    out.putParcelable("host",airNoticeHost);
            }
            return out;
        }
        if ("theme_settings_connections".equals(method)) {
            try {
                if (getContext().getPackageManager().getApplicationInfo("dev.neev.ccnc.settings",0).uid != caller)
                    throw new SecurityException("theme settings only");
            } catch (PackageManager.NameNotFoundException e) { throw new SecurityException("theme settings unavailable"); }
            boolean split=prefs.getBoolean("panel-active",false) && modEnabled();
            Bundle out=new Bundle();
            out.putBoolean("split",split);
            out.putBoolean("rail",split && prefs.getBoolean("climate-rail",false));
            return out;
        }
        if ("apps_picker_host".equals(method)) {
            int navUid;
            try { navUid=getContext().getPackageManager().getApplicationInfo("com.mnsoft.navi",0).uid; }
            catch(PackageManager.NameNotFoundException missing){return new Bundle();}
            if(caller!=navUid)throw new SecurityException("navigation only");
            Bundle response=new Bundle();
            synchronized(PanelConfigProvider.class){
                if(SystemClock.elapsedRealtime()-pickerHostAt<=2500)response.putParcelable("host",pickerHost);
            }
            return response;
        }
        if("climate_display".equals(method)) {
            boolean climate=false;
            try { climate=getContext().getPackageManager().getApplicationInfo("com.hkmc.telematics.service.apps.climate",0).uid==caller; }
            catch(PackageManager.NameNotFoundException ignored) { }
            if(!climate&&caller!=Process.SYSTEM_UID&&caller!=Process.myUid())throw new SecurityException("climate only");
            String mode=prefs.getString("climate-display","stock");
            if(!"stock".equals(mode)&&!"popup".equals(mode)&&!"split".equals(mode))mode="stock";
            Bundle out=new Bundle();out.putString("mode",mode);
            out.putBoolean("page",prefs.getBoolean("climate-page",false));
            return out;
        }
        if(method!=null&&method.startsWith("climate_bridge_")) {
            boolean climate=false;
            try { climate=getContext().getPackageManager().getApplicationInfo("com.hkmc.telematics.service.apps.climate",0).uid==caller; }
            catch(PackageManager.NameNotFoundException ignored) { }
            long now=SystemClock.elapsedRealtime();Bundle out=new Bundle();
            synchronized(climateBridge) {
                if("climate_bridge_publish".equals(method)) {
                    if(!climate)throw new SecurityException("climate only");
                    long session=extras==null?0:extras.getLong("session",0);
                    climateBridge.publish(now,session,extras==null?null:extras.getIntArray("state"));
                    out.putInt("command",climateBridge.take(now,session));
                    return out;
                }
                if("climate_bridge_retire".equals(method)) {
                    if(!climate)throw new SecurityException("climate only");
                    climateBridge.retire(extras==null?0:extras.getLong("session",0));
                    return out;
                }
                if("climate_bridge_open".equals(method)||"climate_bridge_close".equals(method)||"climate_bridge_panel_status".equals(method)) {
                    if(!climate)throw new SecurityException("climate only");
                    long request=extras==null?0:extras.getLong("request",0);
                    if("climate_bridge_open".equals(method)){
                        if("split".equals(prefs.getString("climate-display","stock"))&&prefs.getBoolean("panel-active",false))request=climateBridge.openPanel(now);
                        else request=0;
                        out.putLong("request",request);
                    }else if("climate_bridge_close".equals(method))climateBridge.closePanel(request);
                    if(request>0 && !"climate_bridge_panel_status".equals(method))try{getContext().getContentResolver().notifyChange(CLIMATE_HOST_URI,null);}catch(RuntimeException ignored){}
                    out.putBoolean("shown",climateBridge.panelShown(now,request));
                    out.putBoolean("closed",climateBridge.panelClosed(request));
                    return out;
                }
                if(caller!=Process.SYSTEM_UID)throw new SecurityException("split only");
                if("climate_bridge_host".equals(method)) {
                    climateBridge.host(now,extras!=null&&extras.getBoolean("available",false),extras==null?0:extras.getLong("shown",0));
                    try{getContext().getContentResolver().notifyChange(CLIMATE_PANEL_URI,null);}catch(RuntimeException ignored){}
                    out.putLong("request",climateBridge.panelRequest(now));
                    out.putBoolean("wanted",climateBridge.panelWanted(now));
                    return out;
                }
                if("climate_bridge_state".equals(method)) {
                    out.putLong("session",climateBridge.session(now));
                    out.putIntArray("state",climateBridge.snapshot(now));
                    return out;
                }
                if("climate_bridge_command".equals(method)) {
                    long sequence=climateBridge.enqueue(now,extras==null?0:extras.getLong("session",0),extras==null?0:extras.getInt("action",0));
                    out.putLong("sequence",sequence);
                    if(sequence>0)getContext().getContentResolver().notifyChange(CLIMATE_COMMAND_URI,null);
                    return out;
                }
            }
            throw new IllegalArgumentException("unknown climate bridge method");
        }
        if(method!=null&&method.startsWith("phone_bridge_")){
            boolean phone=false;try{phone=getContext().getPackageManager().getApplicationInfo("com.hkmc.bluetooth",0).uid==caller;}catch(PackageManager.NameNotFoundException ignored){}
            boolean split=caller==Process.SYSTEM_UID;long now=SystemClock.elapsedRealtime();Bundle out=new Bundle();
            synchronized(phoneBridge){
                if("phone_bridge_phone".equals(method)){if(!phone)throw new SecurityException("phone only");phoneBridge.phoneHeartbeat(now,extras==null?0:extras.getInt("capabilities",0),extras==null?null:extras.getString("caller"),extras==null?-1:extras.getInt("privacy",-1),extras==null?0:extras.getLong("session",0));out.putBoolean("panel_ready",phoneBridge.panelReady(now));out.putBoolean("host_available",phoneBridge.hostAvailable(now));out.putInt("command",phoneBridge.take(now));return out;}
                if("phone_bridge_panel".equals(method)){if(!split)throw new SecurityException("split only");phoneBridge.hostHeartbeat(now,extras!=null&&extras.getBoolean("willing",false));phoneBridge.panelHeartbeat(now,extras!=null&&extras.getBoolean("ready",false),extras==null?0:extras.getLong("session",0));out.putInt("capabilities",phoneBridge.capabilities(now));out.putString("caller",phoneBridge.caller(now));out.putInt("privacy",phoneBridge.privacy(now));out.putLong("session",phoneBridge.session(now));return out;}
                if("phone_bridge_command".equals(method)){if(!split)throw new SecurityException("split only");out.putLong("sequence",phoneBridge.enqueue(now,extras==null?0:extras.getInt("action",0),extras==null?0:extras.getLong("session",0)));return out;}
            }
            throw new IllegalArgumentException("unknown phone bridge method");
        }
        if ("theme_bar_heartbeat".equals(method)) {
            if(caller!=Process.SYSTEM_UID)throw new SecurityException("system only");
            boolean active=extras!=null&&extras.getBoolean("active",false);
            boolean preparing=extras!=null&&extras.getBoolean("preparing",false);
            synchronized(PanelConfigProvider.class){long now=SystemClock.elapsedRealtime();railWidth=extras==null?0:extras.getInt("rail_width",0);railShown=extras!=null&&extras.getBoolean("rail_shown",false);railAt=now;themeBarAt=active?now:0;themePreparingAt=preparing?now:0;}
            return new Bundle();
        }
        if ("theme_bar_visible".equals(method)) {
            boolean nav=false;try{nav=getContext().getPackageManager().getApplicationInfo("com.mnsoft.navi",0).uid==caller;}catch(PackageManager.NameNotFoundException ignored){}
            if(!nav)throw new SecurityException("navigation only");
            boolean visible=extras!=null&&extras.getBoolean("visible",false);
            synchronized(PanelConfigProvider.class){themeVisibleAt=visible?SystemClock.elapsedRealtime():0;}
            return new Bundle();
        }
        if ("theme_bar_state".equals(method)) {
            boolean allowed=caller==Process.SYSTEM_UID||caller==Process.myUid();
            if(!allowed)try{allowed=getContext().getPackageManager().getApplicationInfo("com.mnsoft.navi",0).uid==caller;}catch(PackageManager.NameNotFoundException ignored){}
            if(!allowed)throw new SecurityException("navigation only");
            if(extras!=null&&extras.containsKey("light5w")&&extras.containsKey("dark5w")){
                try{
                    if(getContext().getPackageManager().getApplicationInfo("com.mnsoft.navi",0).uid!=caller)
                        throw new SecurityException("navigation only");
                    boolean light=extras.getBoolean("light5w"),dark=extras.getBoolean("dark5w");
                    int lightRgb=extras.getInt("lightRgb",0),darkRgb=extras.getInt("darkRgb",0);
                    if(light!=prefs.getBoolean("light5w",false)||dark!=prefs.getBoolean("dark5w",false)
                        ||lightRgb!=prefs.getInt("lightRgb",0)||darkRgb!=prefs.getInt("darkRgb",0))
                        prefs.edit().putBoolean("light5w",light).putBoolean("dark5w",dark)
                            .putInt("lightRgb",lightRgb).putInt("darkRgb",darkRgb).apply();
                }catch(PackageManager.NameNotFoundException missing){throw new SecurityException("navigation unavailable");}
            }
            Bundle out=new Bundle();long now=SystemClock.elapsedRealtime();
            synchronized(PanelConfigProvider.class){out.putBoolean("rail_shown",railShown&&now>=railAt&&now-railAt<=2500);out.putInt("rail_width",now>=railAt&&now-railAt<=2500&&railWidth>0&&railWidth<=128?railWidth:0);out.putBoolean("configured",prefs.getBoolean("panel-active",false)&&MediaOptions.keepBar(prefs)&&modEnabled());out.putBoolean("active",themeBarAt>0&&now>=themeBarAt&&now-themeBarAt<=2500);out.putBoolean("visible",themeVisibleAt>0&&now>=themeVisibleAt&&now-themeVisibleAt<=2500);out.putBoolean("preparing",themePreparingAt>0&&now>=themePreparingAt&&now-themePreparingAt<=2500);out.putBoolean("allow_other_apps",false);}
            return out;
        }
        if ("request_close".equals(method)) {
            if (!prefs.getBoolean("panel-active",false) || !allowedAddon(caller,prefs)) throw new SecurityException("not an enabled widget");
            synchronized (PanelConfigProvider.class) {long now=SystemClock.elapsedRealtime();if(now-closeAt>=1000)closeAt=now;}
            return new Bundle();
        }
        if ("get_look".equals(method) || "set_look".equals(method)) {
            // One look per element (the user 2026-12-18): written by the theme settings app, read by it too.
            boolean allowed=caller==Process.SYSTEM_UID||caller==Process.myUid();
            if(!allowed){
                for(String writer:new String[]{"dev.neev.ccnc.settings","kr.neev.soundstage"}){
                    try{if(getContext().getPackageManager().getApplicationInfo(writer,0).uid==caller){allowed=true;break;}}
                    catch(PackageManager.NameNotFoundException ignored){}
                }
            }
            if(!allowed)throw new SecurityException("theme or sound stage settings only");
            if("set_look".equals(method)){
                String el=extras==null?null:extras.getString("element"),value=extras==null?null:extras.getString("value");
                if(!Looks.element(el) || !Looks.value(el,value))throw new IllegalArgumentException("element / value");
                android.util.Log.i("CustomSplitUi","set_look uid="+caller+" "+el+"="+value+" was "+Looks.get(prefs,el));
                SharedPreferences.Editor edit=prefs.edit();
                Looks.store(prefs,edit,el,value,extras.getInt("rgb",0),extras.containsKey("rgb"));
                edit.commit();
                getContext().getContentResolver().notifyChange(URI,null);
            }
            Bundle out=new Bundle();
            for(String el:Looks.ELEMENTS){out.putString(el,Looks.get(prefs,el));out.putInt(el+"_rgb",Looks.rgb(prefs,el));}
            return out;
        }
        if ("set_ui".equals(method)) {
            // The ccNC theme settings app changes the shared style / screen mode here (the user 2026-12-16).
            // Only that app, the system and this mod may write; one key per call.
            boolean allowed=caller==Process.SYSTEM_UID||caller==Process.myUid();
            if(!allowed){
                // ccNC theme settings and Sound Stage settings (the user 2026-12-16).
                for(String writer:new String[]{"dev.neev.ccnc.settings","kr.neev.soundstage"}){
                    try{if(getContext().getPackageManager().getApplicationInfo(writer,0).uid==caller){allowed=true;break;}}
                    catch(PackageManager.NameNotFoundException ignored){}
                }
            }
            if(!allowed)throw new SecurityException("theme or sound stage settings only");
            String style=extras==null?null:extras.getString("style"), mode=extras==null?null:extras.getString("mode");
            String drawer=extras==null?null:extras.getString("drawer_style"), voice=extras==null?null:extras.getString("voice_style");
            int given=(style!=null?1:0)+(mode!=null?1:0)+(drawer!=null?1:0)+(voice!=null?1:0);
            if(given!=1)throw new IllegalArgumentException("one of style, mode, drawer_style or voice_style");
            String key=style!=null?"ui-style":mode!=null?"ui-mode":drawer!=null?DRAWER_STYLE:VOICE_STYLE;
            String value=style!=null?style:mode!=null?mode:drawer!=null?drawer:voice;
            // Who changed the look, for the car log (2026-12-16: style flipped to ccnc with no trace).
            android.util.Log.i("CustomSplitUi","set_ui uid="+caller+" "+key+"="+value+" was "+prefs.getString(key,"(unset)"));
            SharedPreferences.Editor edit=prefs.edit();
            if(mode==null){
                if(!"ccnc".equals(value)&&!"pleos".equals(value))throw new IllegalArgumentException("style: ccnc|pleos");
                edit.putString(key,value);
            }else{
                if(!"auto".equals(mode)&&!"black".equals(mode)&&!"white".equals(mode))throw new IllegalArgumentException("mode: auto|black|white");
                edit.putString("ui-mode",mode);
            }
            edit.commit();
            // Open voice recognition and settings screens listen for this.
            getContext().getContentResolver().notifyChange(URI,null);
            Bundle out=new Bundle();
            out.putString("style",prefs.getString("ui-style","pleos"));
            out.putString("mode",prefs.getString("ui-mode","auto"));
            out.putString("drawer_style",prefs.getString(DRAWER_STYLE,"pleos"));
            out.putString("voice_style",prefs.getString(VOICE_STYLE,"pleos"));
            return out;
        }
        if ("voice_answer".equals(method)) {
            // Kakao i answer card read off the stock voice screen (VoiceAnswerTap in com.mobis.voicehandler).
            boolean allowed=caller==Process.SYSTEM_UID||caller==Process.myUid();
            if(!allowed){
                try{allowed=getContext().getPackageManager().getApplicationInfo("com.mobis.voicehandler",0).uid==caller;}
                catch(PackageManager.NameNotFoundException e){allowed=false;}
            }
            if(!allowed)throw new SecurityException("voice recognition only");
            Bundle out=new Bundle();out.putBoolean("stored",kr.blackr.split.voice.VoiceAnswerStore.post(extras));
            // The split process looks for a new answer once a second; wake it now (it re-reads on this URI), so the card
            // and its picture come up without that wait (car 2026-12-18: about 1 s from the picture to the card).
            try{getContext().getContentResolver().notifyChange(CLIMATE_HOST_URI,null);}catch(RuntimeException ignored){}
            out.putInt("seq",kr.blackr.split.voice.VoiceAnswerStore.seq());
            return out;
        }
        if ("voice_overlay".equals(method)) {
            // Only the stock voice recognition app (restyled by VoiceSkin) reports this.
            boolean allowed=caller==Process.SYSTEM_UID||caller==Process.myUid();
            if(!allowed){
                try{allowed=getContext().getPackageManager().getApplicationInfo("com.mobis.voicehandler",0).uid==caller;}
                catch(PackageManager.NameNotFoundException e){allowed=false;}
            }
            if(!allowed)throw new SecurityException("voice recognition only");
            voiceOverlay=extras!=null&&extras.getBoolean("showing",false);voiceOverlayAt=SystemClock.elapsedRealtime();
            return null;
        }
        if ("voice_skin".equals(method)) {
            // Read by the stock voice recognition process and by the ccNC theme (1.0.7+, "style").
            // Keep this name and keep it open to any caller: the theme falls back to ccNC otherwise.
            Bundle out=new Bundle();
            out.putBoolean("enabled",prefs.getBoolean("voice-skin",true));
            // The answer card (weather, …) is shown by the split: the voice skin keeps its look over that scene.
            out.putBoolean("answer_open",prefs.getBoolean("voice-answer-open",true));
            // True while the restyled (top pill) voice window is up: the map, bottom bar and split stay usable.
            out.putBoolean("overlay",voiceOverlayShowing());
            // Theme 1.0.13: separate looks; "style" mirrors voice_style for older readers.
            out.putString("drawer_style",prefs.getString(DRAWER_STYLE,"pleos"));
            out.putString("voice_style",prefs.getString(VOICE_STYLE,"pleos"));
            out.putString("style",prefs.getString(VOICE_STYLE,"pleos"));
            // Colour-only looks (5W, custom, linked to the bar): 0 keeps the element's own colours.
            out.putInt("voice_tint_light",Looks.tint(prefs,"voice",true));out.putInt("voice_tint_dark",Looks.tint(prefs,"voice",false));
            out.putInt("drawer_tint_light",Looks.tint(prefs,"drawer",true));out.putInt("drawer_tint_dark",Looks.tint(prefs,"drawer",false));
            // Shared screen mode: "black" | "white" | "auto" (follow the car's day/night setting).
            out.putString("mode",prefs.getString("ui-mode","auto"));
            return out;
        }
        if (caller != Process.SYSTEM_UID && caller != Process.myUid()) throw new SecurityException("system only");
        if ("stock_status".equals(method)) {
            // Stock split widget data copied by StockStatusTap in the split process (system).
            if(caller!=Process.SYSTEM_UID)throw new SecurityException("split only");
            String kind=extras==null?null:extras.getString("kind");Bundle data=extras==null?null:extras.getBundle("data");
            if("frame_image".equals(kind)){kr.blackr.split.stock.StockFrameStore.save(getContext(),data);return new Bundle();}
            if("frame".equals(kind))kr.blackr.split.stock.StockFrameStore.list(getContext(),data);
            kr.blackr.split.stock.StockStatusStore.post(kind,data);
            if(data!=null)kr.blackr.split.addons.AddonAutoEnable.enableOnce(prefs,kr.blackr.split.stock.StockStatusStore.pageKey(kind));
            return new Bundle();
        }
        if ("voice_answer_latest".equals(method)) {
            // The split process draws the answer as a pop-up card (not a page), the user 2026-12-16.
            kr.blackr.split.voice.VoiceAnswerStore.Answer a=kr.blackr.split.voice.VoiceAnswerStore.latest();
            Bundle out=new Bundle();
            if(a==null)return out;
            out.putInt("seq",a.seq);
            out.putString("title",a.title.isEmpty()?kr.blackr.split.voice.VoiceAnswerText.categoryTitle(a.category):a.title);
            out.putString("subtitle",a.subtitle);out.putString("body",a.body);
            out.putString("category",a.category);
            out.putString("footer",kr.blackr.split.voice.VoiceAnswerText.footer(a.provider,SystemClock.elapsedRealtime()-a.at));
            if(a.image!=null){
                java.io.ByteArrayOutputStream png=new java.io.ByteArrayOutputStream();
                if(a.image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,png)&&png.size()<=900*1024)out.putByteArray("image",png.toByteArray());
            }
            return out;
        }
        if ("apps_picker_register".equals(method)) {
            if(caller!=Process.SYSTEM_UID)throw new SecurityException("system only");
            android.os.ResultReceiver host=extras==null?null:(android.os.ResultReceiver)extras.getParcelable("apps_host");
            synchronized(PanelConfigProvider.class){
                pickerHost=host;
                pickerHostAt=SystemClock.elapsedRealtime();
            }
            return new Bundle();
        }
        if (!"snapshot".equals(method)) throw new IllegalArgumentException("unknown method");
        BuiltinDefaults.ensure(prefs);
        kr.blackr.split.addons.AddonAutoEnable.ensure(getContext(),prefs);
        Set<String> enabled = prefs.getStringSet("enabled", new HashSet<String>());
        ArrayList<String> selected = new ArrayList<String>();
        boolean page = MediaOptions.page(prefs), climatePage = prefs.getBoolean("climate-page",false);
        for (String key : prefs.getString("order", "").split(",")) {
            boolean chosen="builtin/media".equals(key)?page:"builtin/climate".equals(key)?climatePage:enabled.contains(key);
            if (chosen && !selected.contains(key)) selected.add(key);
        }
        if(page&&!selected.contains("builtin/media"))selected.add("builtin/media");
        if(climatePage&&!selected.contains("builtin/climate"))selected.add("builtin/climate");
        Bundle result = new Bundle();
        result.putBoolean("active", prefs.getBoolean("panel-active", false));
        result.putBoolean("rounded_panel",prefs.getBoolean("rounded-panel",true));
        result.putBoolean("show_stock_button",prefs.getBoolean("show-stock-button",true));
        result.putString("theme", prefs.getString("theme", "dark"));
        boolean keepBar = MediaOptions.keepBar(prefs);
        result.putBoolean("media_page_enabled", page);
        result.putString("ui_style",prefs.getString("ui-style","pleos"));
        result.putString("notice_style",Looks.pleos(prefs,"notice")?"pleos":"ccnc");
        result.putInt("notice_tint_light",Looks.tint(prefs,"notice",true));result.putInt("notice_tint_dark",Looks.tint(prefs,"notice",false));
        result.putString("drawer_style",prefs.getString(DRAWER_STYLE,"pleos"));
        result.putString("voice_style",prefs.getString(VOICE_STYLE,"pleos"));
        result.putString("ui_mode",prefs.getString("ui-mode","auto"));
        result.putBoolean("voice_overlay",voiceOverlayShowing());
        result.putBoolean("voice_skin_on",prefs.getBoolean("voice-skin",true));
        result.putInt("voice_answer_seq",kr.blackr.split.voice.VoiceAnswerStore.seq());
        result.putBoolean("voice_answer_open",prefs.getBoolean("voice-answer-open",true));
        result.putInt("palette_light",PanelPalette.color(prefs,true));
        result.putInt("palette_dark",PanelPalette.color(prefs,false));
        result.putBoolean("wheel_button",prefs.getBoolean("wheel-button",true));
        result.putInt("seat_cycle",RailConfiguration.seatCycle(prefs));
        result.putStringArray("rail_items",RailConfiguration.effective(prefs));
        result.putBoolean("climate_rail", prefs.getBoolean("climate-rail",false));
        result.putBoolean("carplay_overlay", prefs.getBoolean("carplay-overlay",true));
        result.putBoolean("call_banner", prefs.getBoolean("call-banner",true));
        result.putBoolean("notice_carplay", prefs.getBoolean("notice-carplay",true));
        result.putBoolean("carplay_auto_open", prefs.getBoolean("carplay-auto-open",false));
        result.putBoolean("rail_covers_footer",prefs.getBoolean("rail-covers-footer",true));
        result.putBoolean("climate_page_enabled", climatePage);
        result.putBoolean("keep_bottom_bar", keepBar);
        result.putString("media_mode", page ? "page" : keepBar ? "bottom" : "off");
        result.putStringArrayList("selected", selected);
        synchronized (PanelConfigProvider.class) { result.putLong("close_at",closeAt); }
        return result;
    }
    private boolean modEnabled(){
        try{java.io.FileInputStream in=new java.io.FileInputStream("/data/hmgapi/public/state.json");try{java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1){if(out.size()+n>131072)return false;out.write(buffer,0,n);}org.json.JSONObject root=new org.json.JSONObject(new String(out.toByteArray(),"UTF-8"));org.json.JSONObject mods=root.optJSONObject("mods");org.json.JSONObject mod=mods==null?null:(mods.optJSONObject("new-gen-theme-for-5w")!=null?mods.optJSONObject("new-gen-theme-for-5w"):mods.optJSONObject("custom-split-main"));return mod!=null&&Boolean.TRUE.equals(mod.opt("enabled"));}finally{in.close();}}catch(Exception e){return false;}catch(LinkageError e){return false;}
    }
    private boolean allowedAddon(int uid,SharedPreferences prefs) {
        if(uid==Process.SYSTEM_UID||uid==Process.myUid())return true;
        Set<String> enabled=prefs.getStringSet("enabled",new HashSet<String>());
        for(String key:prefs.getString("order","").split(",")){
            if(!enabled.contains(key))continue;int delimiter=key.indexOf('#');if(delimiter<=0)continue;
            ComponentName component=ComponentName.unflattenFromString(key.substring(0,delimiter));if(component==null)continue;
            try { if(getContext().getPackageManager().getApplicationInfo(component.getPackageName(),0).uid==uid)return true; }
            catch(PackageManager.NameNotFoundException ignored) { }
        }
        return false;
    }
    @Override public Cursor query(Uri u,String[] p,String s,String[] a,String o){throw new UnsupportedOperationException();}
    @Override public String getType(Uri u){return null;}
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
