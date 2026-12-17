package dev.neev.ccnc.settings;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;

public final class ThemeSettings extends ContentProvider {
    static final Uri URI = Uri.parse("content://dev.neev.ccnc.settings/options");
    static final String FILE = "options";
    static final String[] KEYS = {"palette-light","palette-dark","progress-color","route_button_style","route_button_target","mode","favorite"};
    @Override public boolean onCreate() { return true; }
    @Override public synchronized Bundle call(String method,String arg,Bundle seed) {
        SharedPreferences prefs = getContext().getSharedPreferences(FILE,0);
        Bundle out = new Bundle();
        if ("palette".equals(method)) {
            for (String key : new String[]{"palette-light","palette-dark"}) out.putString(key,prefs.getString(key,"ccnc"));
            return out;
        }
        if ("ui".equals(method)) {
            // Style and screen mode when the custom split mod is absent (read by the theme's UiStyle).
            // "style" is the voice-recognition / panel style; the app drawer has its own.
            out.putString("style",prefs.getString("ui-voice_style",prefs.getString("ui-style","pleos")));
            out.putString("voice_style",prefs.getString("ui-voice_style",prefs.getString("ui-style","pleos")));
            out.putString("drawer_style",prefs.getString("ui-drawer_style","pleos"));
            out.putString("mode",prefs.getString("ui-mode","auto"));
            return out;
        }
        if (!"sync".equals(method)) throw new UnsupportedOperationException(method);
        try {
            if (Binder.getCallingUid()!=getContext().getPackageManager().getApplicationInfo("com.mnsoft.navi",0).uid)
                throw new SecurityException("Navigation settings owner required");
        } catch (android.content.pm.PackageManager.NameNotFoundException e) { throw new SecurityException(e); }
        synchronized (ThemeSettings.class) {
            SharedPreferences.Editor editor=prefs.edit();
            for (String key : KEYS) {
                String value=prefs.getString(key,null);
                if (value==null && seed!=null && seed.getString(key)!=null) {
                    value=seed.getString(key);editor.putString(key,value);
                }
                // First install (2026-12-17): the centre swipe opens Apps unless something was chosen before.
                if (value==null && "mode".equals(key)) { value="apps"; editor.putString(key,value); }
                if (value!=null) out.putString(key,value);
            }
            editor.apply();
        }
        return out;
    }
    public Cursor query(Uri u,String[] p,String s,String[] a,String o){throw new UnsupportedOperationException();}
    public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
    public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    public String getType(Uri u){return null;}
}
