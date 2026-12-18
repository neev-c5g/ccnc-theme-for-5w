package dev.neev.ccnc_media;

import android.content.Context;
import android.os.Bundle;
import android.os.SystemClock;

/**
 * Shared ccNC / Pleos look, chosen in the custom split settings
 * (kr.blackr.customsplit SharedPreferences "ui-style"). The theme reads it through the
 * split provider's open "voice_skin" call, whose "style" is "ccnc" or "pleos".
 * Without the split mod the ccNC theme settings app's "ui" call answers with the same keys;
 * on any failure the theme stays ccNC / auto.
 * The same reply carries "mode" (auto/black/white), the shared display mode.
 * Values are cached for two seconds because they are read while drawing.
 */
public final class UiStyle {
    static final String AUTHORITY = "kr.blackr.customsplit.config";
    /** ccNC theme settings app: holds the same two values when the split mod is not installed. */
    static final String THEME_SETTINGS = "dev.neev.ccnc.settings";
    public static final String PLEOS = "pleos", CCNC = "ccnc";
    /** Windows, panels and bar buttons. */
    public static final float CCNC_RADIUS = 10f, PLEOS_RADIUS = 24f;
    /** Icons and other small elements. */
    public static final float CCNC_SMALL = 10f, PLEOS_SMALL = 14f;
    static final long TTL = 2000;
    private static volatile Context app;
    private static volatile boolean cached = true;
    /** App drawer style, set separately from the voice-recognition / panel style. */
    private static volatile boolean cachedDrawer = true;
    public static final String DRAWER_KEY = "drawer_style", VOICE_KEY = "voice_style";
    private static volatile long cachedAt = Long.MIN_VALUE;

    /** Pure parse of the provider reply; anything but "pleos" is ccNC. */
    /** Drawer style: "drawer_style" when the provider has it, otherwise the shared "style". */
    static boolean parseDrawer(Bundle reply) {
        if (reply != null && reply.getString(DRAWER_KEY) != null) return !CCNC.equals(reply.getString(DRAWER_KEY));
        return parse(reply);
    }
    public static boolean drawerPleos(Context context) { refresh(context); return cachedDrawer; }
    /**
     * Colour-only drawer looks (5W, custom, linked to the bar; 2026-12-18): the ccNC sheet takes this
     * background. 0 keeps its own colours; the Pleos drawer is never tinted.
     */
    private static volatile int drawerTintLight, drawerTintDark;
    public static int drawerTint(Context context, boolean light) { refresh(context); return light ? drawerTintLight : drawerTintDark; }
    /** Readable text colour on a background. */
    public static int ink(int background) {
        int r = (background >> 16) & 255, g = (background >> 8) & 255, b = background & 255;
        return r * 299 + g * 587 + b * 114 > 145000 ? 0xff121619 : 0xffffffff;
    }
    static boolean parse(Bundle reply) {
        // Pleos is the default: only an explicit "ccnc" selects the ccNC style.
        return reply == null || !CCNC.equals(reply.getString("style"));
    }
    /** Display mode from the reply: 1 black, 2 white, 0 auto (follow the vehicle's day/night). */
    static int parseMode(Bundle reply) {
        String mode = reply == null ? null : reply.getString("mode");
        return "black".equals(mode) ? MODE_BLACK : "white".equals(mode) ? MODE_WHITE : MODE_AUTO;
    }
    static final int MODE_AUTO = 0, MODE_BLACK = 1, MODE_WHITE = 2;
    private static volatile int cachedMode = MODE_AUTO;

    private static void refresh(Context context) {
        long now = SystemClock.elapsedRealtime();
        if (cachedAt != Long.MIN_VALUE && now >= cachedAt && now - cachedAt < TTL) return;
        if (context == null) context = application();
        Bundle reply = null;
        if (context != null) {
            try {
                if (context.getPackageManager().resolveContentProvider(AUTHORITY, 0) != null)
                    reply = context.getContentResolver().call(android.net.Uri.parse("content://" + AUTHORITY), "voice_skin", null, null);
                else if (context.getPackageManager().resolveContentProvider(THEME_SETTINGS, 0) != null)
                    reply = context.getContentResolver().call(android.net.Uri.parse("content://" + THEME_SETTINGS), "ui", null, null);
            } catch (RuntimeException unavailable) { reply = null; }
        }
        cached = parse(reply); cachedDrawer = parseDrawer(reply); cachedMode = parseMode(reply);
        drawerTintLight = reply == null ? 0 : reply.getInt("drawer_tint_light", 0);
        drawerTintDark = reply == null ? 0 : reply.getInt("drawer_tint_dark", 0);
        cachedAt = now;
    }
    public static boolean pleos(Context context) { refresh(context); return cached; }

    /** Pure: apply a forced black/white mode to a Configuration.uiMode value. */
    static int applyMode(int uiMode, int mode) {
        if (mode == MODE_BLACK) return (uiMode & ~0x30) | 0x20;
        if (mode == MODE_WHITE) return (uiMode & ~0x30) | 0x10;
        return uiMode;
    }
    /** Patched in after every Configuration.uiMode read in the installed DEX. */
    public static int uiMode(int uiMode) { refresh(null); return applyMode(uiMode, cachedMode); }
    /** Pleos black / white palette (shared with the split mod and the stock-voice skin). */
    public static final int PLEOS_DARK_BG = 0xff131417, PLEOS_DARK_CARD = 0xff313236, PLEOS_DARK_LINE = 0xff444549,
        PLEOS_DARK_BUTTON = 0xff44464e, PLEOS_DARK_PRESSED = 0xff55575f, PLEOS_DARK_INK = 0xfff4f5f8, PLEOS_DARK_MUTED = 0xff9e9fa4,
        PLEOS_DARK_SELECTED = 0xff35a8ed, PLEOS_DARK_OFF = 0xff5a5c64, PLEOS_DARK_ACCENT = 0xff35a8ed;
    public static final int PLEOS_LIGHT_BG = 0xffffffff, PLEOS_LIGHT_CARD = 0xfff0f0f3, PLEOS_LIGHT_LINE = 0xffe4e4e8,
        PLEOS_LIGHT_BUTTON = 0xffe4e4e8, PLEOS_LIGHT_INK = 0xff141414, PLEOS_LIGHT_MUTED = 0xff656468,
        PLEOS_LIGHT_SELECTED = 0xff35a8ed, PLEOS_LIGHT_ACCENT = 0xff35a8ed, PLEOS_LIGHT_TRACK = 0xffcfd0d2, PLEOS_LIGHT_PRESSED = 0xffcfd0d2;

    /** Pure: the Pleos replacement for a ccNC / 5W color drawn by the installed theme. */
    static int pleosColor(int color, boolean night) {
        switch (color) {
            case 0xff24282d: case 0xff292a2b: case 0xff45545f: case 0xffe1deda:   // volume window
            case 0xff303a42: case 0xffe4e8ea:                                     // map guide card
                return night ? PLEOS_DARK_CARD : PLEOS_LIGHT_CARD;
            case 0xfff1f5f8: case 0xff212b2e: return night ? PLEOS_DARK_INK : PLEOS_LIGHT_INK;
            case 0xff8edcf4: case 0xff155575: case 0xff17617a: case 0xff63d6f6: return night ? PLEOS_DARK_ACCENT : PLEOS_LIGHT_ACCENT;
            case 0xff82929a: case 0xff72869a: return night ? PLEOS_DARK_OFF : PLEOS_LIGHT_TRACK;
            case 0xff303941: case 0xffe7e9ea: return night ? PLEOS_DARK_BUTTON : PLEOS_LIGHT_BUTTON;  // map buttons
            case 0xff79878d: case 0xff91a0a8: return night ? PLEOS_DARK_MUTED : PLEOS_LIGHT_MUTED;
            default: return color;
        }
    }
    /** Patched in after the theme's color constants; unchanged in the ccNC style. */
    public static int color(int color) {
        refresh(null);
        if (!cached) return color;
        Context context = application();
        int ui = context == null ? 0x20 : context.getResources().getConfiguration().uiMode;
        return pleosColor(color, (applyMode(ui, cachedMode) & 0x30) == 0x20);
    }
    public static float radius(Context context) { return pleos(context) ? PLEOS_RADIUS : CCNC_RADIUS; }
    public static float smallRadius(Context context) { return pleos(context) ? PLEOS_SMALL : CCNC_SMALL; }
    /** Context-free forms for call sites patched into the installed DEX. */
    public static float radius() { return radius(null); }
    /** Volume window: a little rounder than the other panels in Pleos (32 px), ccNC unchanged. */
    public static final float PLEOS_VOLUME_RADIUS = 32f;
    /** the user 2026-12-16: 32 px was too round; the volume window uses the ccNC 10 px in every style. */
    public static float volumeRadius() { return CCNC_RADIUS; }
    public static float smallRadius() { return smallRadius(null); }

    private static Context application() {
        Context current = app;
        if (current != null) return current;
        try {
            Object value = Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
            if (value instanceof Context) app = current = (Context) value;
        } catch (Exception | LinkageError ignored) {}
        return current;
    }
    private UiStyle() {}
}
