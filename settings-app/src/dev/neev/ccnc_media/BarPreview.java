package dev.neev.ccnc_media;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * Settings-app preview of the map bottom bar and the media volume window, drawn with the
 * geometry, colors, fonts and icons of the installed theme (RouteBarView, BottomMediaView,
 * VolumePanelHook.Panel and the style patch) on a 1920 x 85 canvas scaled to the view width.
 */
public final class BarPreview extends View {
    public static final int SCREEN = 1920, HEIGHT = 85;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RouteSymbol back = new RouteSymbol(5), home = new RouteSymbol(3), menu = new RouteSymbol(4), arrow = new RouteSymbol(2);
    private RouteSymbol shortcutSymbol = new RouteSymbol(7);
    private Drawable shortcutApp;
    private boolean light, fiveW, shortcut, volume, pleosVolume, carPlay = true;
    private int custom, progressColor = 0xffffd99c;
    private String place = "서울특별시 중구", title = "곡 제목", artist = "아티스트";

    public BarPreview(Context context) { super(context); }

    /** palette is "ccnc", "5w" or "#RRGGBB" for the shown day/night mode. */
    public void setTheme(boolean light, String palette, int progressColor) {
        this.light = light; fiveW = "5w".equals(palette); custom = parseCustom(palette); this.progressColor = progressColor; invalidate();
    }
    /** target: "Apps", "설정", "미디어 재생·일시정지", or an app; icon is the app's icon or null. */
    public void setShortcut(boolean right, String target, Drawable appIcon) {
        shortcut = right;
        shortcutSymbol = new RouteSymbol("미디어 재생·일시정지".equals(target) ? 9 : "설정".equals(target) ? 10 : 7);
        shortcutApp = appIcon; invalidate();
    }
    public void setVolume(boolean visible, boolean pleos) { volume = visible; pleosVolume = pleos; invalidate(); }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        setMeasuredDimension(width, Math.round(width * (float) HEIGHT / SCREEN));
    }

    @Override protected void onDraw(Canvas canvas) {
        float scale = getWidth() / (float) SCREEN;
        int save = canvas.save();
        canvas.scale(scale, scale);
        drawBar(canvas);
        if (volume) drawVolume(canvas);
        canvas.restoreToCount(save);
    }

    // RouteBarView.theme / BottomMediaView.updateTheme colors.
    private int barColor() { return custom != 0 ? custom : fiveW ? (light ? 0xfff5f2f0 : 0xff353638) : (light ? 0xff50616d : 0xff26343e); }

    private void drawBar(Canvas c) {
        int bar = barColor();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(bar);
        c.drawRect(0, 0, SCREEN, HEIGHT, paint);
        int ink = custom != 0 ? RouteButtonPalette.ink(RouteButtonPalette.inset(custom)) : fiveW && light ? 0xff212b2e : 0xfff3f4f1;
        int keyInk = custom != 0 ? RouteButtonPalette.ink(custom) : ink;
        // Route part: width up to the media start, three 8% keys, then the capsule up to x=1401.
        int routeWidth = SCREEN - Math.round(SCREEN * .245f);
        float screen = routeWidth / (1f - .245f);
        int key = Math.round(screen * .08f);
        RouteSymbol[] keys = {back, home, menu};
        for (int i = 0; i < 3; i++) symbol(c, keys[i], i * key + key / 2f, HEIGHT / 2f, 34, keyInk);
        int capsuleHeight = Math.round(HEIGHT * .89f);
        float left = 3 * key + Math.round(screen * .032f), right = Math.round(screen * 1401f / 1920f);
        float top = (HEIGHT - capsuleHeight) / 2f;
        paint.setColor(custom != 0 ? inset(custom) : fiveW ? (light ? 0xffe1deda : 0xff292a2b) : (light ? 0xff394854 : 0xff1c2934));
        float radius = Math.min(44f, capsuleHeight / 2f);
        c.drawRoundRect(new RectF(left, top, right, top + capsuleHeight), radius, radius, paint);
        float inner = Math.round(screen * .002f);
        float x = left + inner + Math.round(screen * .022f);
        symbol(c, arrow, x + 16, HEIGHT / 2f, 32, ink);
        float textEnd = right - inner - Math.round(screen * .0115f);
        if (shortcut) {
            int circle = Math.round(capsuleHeight * .92f), gap = Math.round(screen * .0045f);
            float cx = right - inner - circle / 2f;
            int fill = RouteButtonPalette.circle(light, fiveW, custom);
            paint.setColor(fill);
            c.drawCircle(cx, HEIGHT / 2f, Math.min(34f, circle / 2f), paint);
            if (shortcutApp != null) {
                shortcutApp.setBounds(Math.round(cx - 17), Math.round(HEIGHT / 2f - 17), Math.round(cx + 17), Math.round(HEIGHT / 2f + 17));
                shortcutApp.draw(c);
            } else symbol(c, shortcutSymbol, cx, HEIGHT / 2f, 34, RouteButtonPalette.ink(fill));
            textEnd = cx - circle / 2f - gap - Math.round(screen * .0115f);
        }
        paint.setColor(ink);
        paint.setTypeface(regular());
        paint.setTextSize(28);
        paint.setTextAlign(Paint.Align.LEFT);
        float textX = x + 32 + Math.round(screen * .01f);
        Paint.FontMetrics fm = paint.getFontMetrics();
        float baseline = HEIGHT / 2f - (fm.ascent + fm.descent) / 2f;
        int clip = c.save();
        c.clipRect(textX, 0, Math.max(textX, textEnd), HEIGHT);
        c.drawText(place, textX, baseline, paint);
        c.restoreToCount(clip);
        drawMedia(c, routeWidth);
    }

    // BottomMediaView: 85 px artwork, CarPlay mark, title and artist, 3 px progress line on top.
    private void drawMedia(Canvas c, int start) {
        float art = start + HEIGHT;
        paint.setShader(new android.graphics.LinearGradient(start, 0, art, HEIGHT, 0xff6a3d9a, 0xffe0785a, android.graphics.Shader.TileMode.CLAMP));
        c.drawRect(start, 0, art, HEIGHT, paint);
        paint.setShader(null);
        float x = art;
        if (carPlay) {
            float size = Math.min(66 * .70f, HEIGHT * .56f);
            int save = c.save();
            c.translate(x + 66 * .59f, HEIGHT * .5f);
            c.scale(size, size);
            paint.setColor(RouteButtonPalette.ink(barColor()));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(.095f);
            c.drawArc(new RectF(-.45f, -.45f, .45f, .45f), 27f, 306f, false, paint);
            paint.setStyle(Paint.Style.FILL);
            Path triangle = new Path();
            triangle.moveTo(-.115f, -.22f); triangle.lineTo(.24f, 0); triangle.lineTo(-.115f, .22f); triangle.close();
            c.drawPath(triangle, paint);
            c.restoreToCount(save);
            x += 66;
        }
        float density = getResources().getDisplayMetrics().density, sp = getResources().getDisplayMetrics().scaledDensity;
        x += Math.round(6 * density);
        float end = SCREEN - Math.round(4 * density);
        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG), artistPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setTypeface(regular()); artistPaint.setTypeface(regular());
        titlePaint.setTextSize(19 * sp); artistPaint.setTextSize(16 * sp);
        titlePaint.setColor(custom != 0 ? appInk(custom) : fiveW && light ? 0xff212b2e : 0xfff5f6f4);
        artistPaint.setColor(custom != 0 ? appInk(custom) : fiveW && light ? 0xff384449 : 0xffd5dce0);
        Paint.FontMetrics t = titlePaint.getFontMetrics(), a = artistPaint.getFontMetrics();
        float h1 = t.bottom - t.top, h2 = a.bottom - a.top, y = (HEIGHT - h1 - h2) / 2f;
        int clip = c.save();
        c.clipRect(x, 0, end, HEIGHT);
        c.drawText(title, x, y - t.top, titlePaint);
        c.drawText(artist, x, y + h1 - a.top, artistPaint);
        c.restoreToCount(clip);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(light ? 0x663f484b : 0x66ffffff);
        c.drawRect(art, 0, SCREEN, 3, paint);
        paint.setColor(progressColor);
        c.drawRect(art, 0, art + (SCREEN - art) * .6f, 3, paint);
    }

    // VolumePanelHook.Panel.onDraw with the style patch (Pleos colors and corner radius).
    private void drawVolume(Canvas c) {
        int art = SCREEN * 1401 / 1920;
        float w = Math.max(1, Math.min(SCREEN, 2 * (art - SCREEN / 2))), h = HEIGHT, cy = h * .5f;
        int save = c.save();
        c.translate((SCREEN - w) / 2f, 0);
        c.clipRect(0, 0, w, h);
        int fg = custom != 0 ? appInk(inset(custom)) : style(fiveW && light ? 0xff212b2e : 0xfff1f5f8);
        int accent = custom != 0 ? (fg == 0xffffffff ? style(0xff8edcf4) : style(0xff155575)) : style(fiveW && light ? 0xff17617a : light ? 0xff8edcf4 : 0xff63d6f6);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(custom != 0 ? inset(custom) : style(fiveW ? (light ? 0xffe1deda : 0xff292a2b) : (light ? 0xff45545f : 0xff24282d)));
        float radius = h * (pleosVolume ? UiStyle.PLEOS_VOLUME_RADIUS : 20f) / 85f;
        c.drawRoundRect(new RectF(0, 0, w, h + radius), radius, radius, paint);
        String label = "미디어";
        paint.setColor(fg); paint.setTypeface(Typeface.create("devicedefault", Typeface.NORMAL)); paint.setTextSize(h * .36f); paint.setTextAlign(Paint.Align.LEFT);
        float labelWidth = paint.measureText(label);
        float baseline = cy - (paint.ascent() + paint.descent()) / 2;
        c.drawText(label, w * .14f, baseline, paint);
        float ih = h * 1.07f, sx = Math.max(w * .265f, w * .14f + labelWidth + h * .12f), shift = sx - w * .265f;
        Path speaker = new Path();
        speaker.moveTo(sx, cy - ih * .075f); speaker.lineTo(sx + ih * .08f, cy - ih * .075f); speaker.lineTo(sx + ih * .18f, cy - ih * .16f);
        speaker.lineTo(sx + ih * .18f, cy + ih * .16f); speaker.lineTo(sx + ih * .08f, cy + ih * .075f); speaker.lineTo(sx, cy + ih * .075f); speaker.close();
        c.drawPath(speaker, paint);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.7f); paint.setStrokeCap(Paint.Cap.ROUND);
        float ax = sx + ih * .15f;
        for (int n = 0; n < 2; n++) { float r = ih * (.11f + n * .07f); c.drawArc(new RectF(ax - r, cy - r, ax + r, cy + r), -45, 90, false, paint); }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(accent); paint.setTypeface(Typeface.create("devicedefault", Typeface.BOLD)); paint.setTextSize(h * .36f);
        float numberBaseline = cy - (paint.ascent() + paint.descent()) / 2;
        c.drawText("18", w * .315f + shift, numberBaseline, paint);
        float start = Math.min(w * .78f, w * .375f + shift), end = w * .86f;
        paint.setStrokeWidth(5.3f); paint.setStrokeCap(Paint.Cap.ROUND); paint.setColor(style(light ? 0xff82929a : 0xff72869a));
        c.drawLine(start, cy, end, cy, paint);
        paint.setColor(accent);
        c.drawLine(start, cy, start + (end - start) * (18f / 45f), cy, paint);
        paint.setTypeface(null);
        c.restoreToCount(save);
    }

    private int style(int color) { return pleosVolume ? UiStyle.pleosColor(color, !light) : color; }

    private static void symbol(Canvas c, RouteSymbol symbol, float cx, float cy, int size, int ink) {
        symbol.setColorFilter(new PorterDuffColorFilter(ink, PorterDuff.Mode.SRC_IN));
        symbol.setBounds(Math.round(cx - size / 2f), Math.round(cy - size / 2f), Math.round(cx + size / 2f), Math.round(cy + size / 2f));
        symbol.draw(c);
    }
    private static Typeface face;
    private static Typeface regular() {
        if (face == null) try { face = Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf"); }
        catch (RuntimeException unavailable) { face = Typeface.create("devicedefault", Typeface.NORMAL); }
        return face;
    }
    static int parseCustom(String value) {
        if (value == null || value.length() != 7 || value.charAt(0) != '#') return 0;
        try { return Color.parseColor(value); } catch (IllegalArgumentException invalid) { return 0; }
    }
    static int inset(int color) { return Color.rgb(Math.round(Color.red(color) * .84f), Math.round(Color.green(color) * .84f), Math.round(Color.blue(color) * .84f)); }
    /** AppSlot.ink: dark ink on light colors, white otherwise. */
    static int appInk(int color) {
        double l = 0; double[] weights = {.2126, .7152, .0722};
        for (int i = 0; i < 3; i++) { double v = (color >> (16 - 8 * i) & 255) / 255.; l += weights[i] * (v <= .04045 ? v / 12.92 : Math.pow((v + .055) / 1.055, 2.4)); }
        return l > .179 ? 0xff121619 : Color.WHITE;
    }
}
