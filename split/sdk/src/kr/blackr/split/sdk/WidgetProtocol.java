package kr.blackr.split.sdk;

/** Versioned Messenger IPC contract. Add-on services are discovered, then bound explicitly. */
public final class WidgetProtocol {
    private WidgetProtocol() {}
    public static final int VERSION=1;
    public static final String SERVICE_ACTION="kr.blackr.customsplit.action.WIDGET_PROVIDER";
    public static final String META_ID="kr.blackr.customsplit.widget.ID";
    public static final String META_TITLE="kr.blackr.customsplit.widget.TITLE";
    public static final String META_SHOW_TITLE="kr.blackr.customsplit.widget.SHOW_TITLE";
    public static final String META_VERSION="kr.blackr.customsplit.widget.VERSION";
    public static final String KEY_THEME="theme", THEME_LIGHT="light", THEME_DARK="dark";
    /** Optional opaque panel background color for providers that adapt their own foreground. */
    public static final String KEY_PANEL_COLOR="panel_color";
    public static final String KEY_FOREGROUND_COLOR="foreground_color", KEY_ACCENT_COLOR="accent_color";
    public static final String KEY_BUTTON_COLOR="button_color", KEY_BUTTON_FOREGROUND_COLOR="button_foreground_color";
    public static final String KEY_VERSION="version", KEY_INSTANCE="instance", KEY_REMOTE_VIEWS="remote_views", KEY_ERROR="error";
    /** Optional (host 1.0.10+): the user's look, "ccnc" or "pleos". Missing means ccNC. */
    public static final String KEY_UI_STYLE="ui_style", STYLE_CCNC="ccnc", STYLE_PLEOS="pleos";
    /** Optional (host 1.0.10+): corner radius in px the host uses for windows in this style (ccNC 10, Pleos 24). */
    public static final String KEY_CORNER_RADIUS="corner_radius";
    /** Small elements such as app icons in Pleos use this radius in px; ccNC keeps the window radius. */
    public static final String KEY_SMALL_CORNER_RADIUS="small_corner_radius";

    /** Host package; also holds the shared projection icons (see SHARED_ICON_*). */
    public static final String HOST_PACKAGE="kr.blackr.customsplit";
    /** ContentResolver.call target for the calls below. Always handle a missing host or a refusal. */
    public static final String CONFIG_URI="content://kr.blackr.customsplit.config";
    /** Selected provider only: ask the host to close the split panel (e.g. before opening a full-screen app). */
    public static final String CALL_REQUEST_CLOSE="request_close";
    /** Anyone: read the user's look. Result Bundle: RESULT_STYLE ("ccnc" | "pleos"). */
    public static final String CALL_STYLE="voice_skin", RESULT_STYLE="style";
    /** Same call: shared screen mode, MODE_BLACK | MODE_WHITE | MODE_AUTO (follow the car). Host 1.0.10+. */
    /** Theme settings app only: extras "style" or "mode" (one per call). Host 1.0.10+. */
    public static final String CALL_SET_UI="set_ui";
    public static final String RESULT_MODE="mode", MODE_BLACK="black", MODE_WHITE="white", MODE_AUTO="auto";
    /** Drawable names in HOST_PACKAGE; one image per source, tint it with the foreground color. */
    public static final String SHARED_ICON_CARPLAY="media_source_carplay", SHARED_ICON_ANDROID_AUTO="media_source_android_auto";
    /** Host -> add-on: subscribe to one visible widget; replyTo receives frames. */
    public static final int SUBSCRIBE=1;
    /** Host -> add-on: immediately stop producing updates for this instance. */
    public static final int UNSUBSCRIBE=2;
    /** Add-on -> host: one RemoteViews frame with the same instance token. */
    public static final int FRAME=3;
    /** Add-on -> host: short user-visible failure, with the same token. */
    public static final int FAILURE=4;
}
