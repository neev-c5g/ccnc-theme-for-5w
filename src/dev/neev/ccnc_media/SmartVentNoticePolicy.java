package dev.neev.ccnc_media;

/** Exact start notice observed in the captured stock climate APK's notification code.
 * This policy only classifies events; it does not install a hook or suppress a notice. */
final class SmartVentNoticePolicy {
    static final String PACKAGE = "com.hkmc.telematics.service.apps.climate";
    static final String TAG = "ClimateNotification_SmartVent";
    static final int ID = 15;
    static final String START_TEXT = "지능형 공기 순환이 시작됩니다.";

    static boolean isStart(String packageName, String tag, int id, CharSequence text) {
        return PACKAGE.equals(packageName) && TAG.equals(tag) && ID == id
                && text != null && START_TEXT.contentEquals(text);
    }

    private SmartVentNoticePolicy() {}
}
