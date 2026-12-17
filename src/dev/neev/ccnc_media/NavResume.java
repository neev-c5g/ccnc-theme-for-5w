package dev.neev.ccnc_media;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The stock navigation keeps its last render mode after voice recognition (or any
 * other system app) hands the screen back, until the map is touched. The bottom bar
 * then stays hidden although the normal map is showing again.
 *
 * Wraps NavigationRenderMode.observedNormalMapCandidate: a mode other than 1 is still
 * treated as the normal map when navigation took the screen back from a system app
 * while its kept scene was Map_Normal, and the mode has not changed since then.
 * Any later mode change (menu, route preview, list) hides the bar as before.
 */
final class NavResume {
    private NavResume() {}

    static final Pattern TOP = Pattern.compile("^(\\d\\d-\\d\\d \\d\\d:\\d\\d:\\d\\d\\.\\d+)\\s+(\\d+)\\s+\\d+\\s+[VDIWEF]\\s+ExSL\\s*:.*top app updated: change app\\. screen\\(1\\), prev\\((\\d+)\\), cur\\((\\d+)\\).*$");
    static final Pattern KEPT = Pattern.compile("^(\\d\\d-\\d\\d \\d\\d:\\d\\d:\\d\\d\\.\\d+)\\s+(\\d+)\\s+\\d+\\s+[VDIWEF]\\s+ExSL\\s*:.*SystemApp Changed Navi to System\\. Keep Navi's Scene\\[([^\\]]+)\\].*$");
    static final int NAVI_APP = 3;

    /** Wall-clock ms when navigation returned to the top with Map_Normal kept, or 0. */
    static volatile long returnedAt;
    static volatile boolean naviTop = true;
    static volatile String keptScene = "Map_Normal";

    private static boolean init;
    private static Integer lastMode;
    private static long modeChangedAt;
    private static volatile boolean running;
    private static long lastStart;

    static final String VOICE = "com.mobis.voicehandler";

    /**
     * Foreground apps that keep the map's bottom bar on screen while navigation is paused:
     * the stock seat popup (as before) and voice recognition.
     */
    static boolean hold(android.content.ComponentName top) {
        return warmer(top) || voice(top);
    }

    /** Same test as WarmerBar.warmer (the stock seat heat/vent popup). */
    static final String CLIMATE = "com.hkmc.telematics.service.apps.climate";
    static boolean warmer(android.content.ComponentName top) {
        return top != null && CLIMATE.equals(top.getPackageName()) && (CLIMATE + ".activities.SeatHeatVentPopup").equals(top.getClassName());
    }

    static boolean voice(android.content.ComponentName top) {
        return top != null && VOICE.equals(top.getPackageName());
    }

    static boolean normalMap(Integer mode) {
        return decide(mode, System.currentTimeMillis());
    }

    static synchronized boolean decide(Integer mode, long now) {
        if (!init) { init = true; lastMode = mode; modeChangedAt = now; }
        else if (mode == null ? lastMode != null : !mode.equals(lastMode)) { lastMode = mode; modeChangedAt = now; }
        start(now);
        if (mode == null) return false;
        if (mode.intValue() == 1) return true;
        return naviTop && returnedAt > modeChangedAt;
    }

    /** Applies one logcat line; pid is the navigation process. */
    static void line(String line, int pid, long now) {
        if (line == null) return;
        Matcher m = KEPT.matcher(line);
        if (m.matches() && Integer.toString(pid).equals(m.group(2))) { keptScene = m.group(3); return; }
        m = TOP.matcher(line);
        if (!m.matches() || !Integer.toString(pid).equals(m.group(2))) return;
        int cur;
        try { cur = Integer.parseInt(m.group(4)); } catch (NumberFormatException e) { return; }
        if (cur != NAVI_APP) { naviTop = false; return; }
        naviTop = true;
        long t = time(m.group(1), now);
        if (t > 0 && "Map_Normal".equals(keptScene)) returnedAt = t;
    }

    static long time(String stamp, long now) {
        try {
            SimpleDateFormat year = new SimpleDateFormat("yyyy", Locale.US);
            SimpleDateFormat date = new SimpleDateFormat("yyyy MM-dd HH:mm:ss.SSS", Locale.US);
            date.setLenient(false);
            long t = date.parse(year.format(new Date(now)) + " " + stamp).getTime();
            return t <= now + 1000 ? t : 0;
        } catch (ParseException e) { return 0; } catch (RuntimeException e) { return 0; }
    }

    private static void start(long now) {
        if (running || now - lastStart < 5000) return;
        running = true; lastStart = now;
        Thread t = new Thread(new Runnable() { public void run() {
            java.lang.Process p = null;
            try {
                int pid = android.os.Process.myPid();
                p = new ProcessBuilder("/system/bin/logcat", "-v", "threadtime", "-s", "ExSL:V", "*:S").redirectErrorStream(true).start();
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
                String l;
                while ((l = r.readLine()) != null) {
                    if (l.indexOf("SessionInteraction") < 0) continue;
                    line(l, pid, System.currentTimeMillis());
                }
            } catch (Exception ignored) {
            } catch (LinkageError ignored) {
            } finally {
                if (p != null) p.destroy();
                running = false;
            }
        }}, "neev-nav-resume");
        t.setDaemon(true);
        t.start();
    }
}
