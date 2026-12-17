package dev.neev.ccnc_media;

public final class SmartVentNoticePolicyTest {
    private static void check(boolean value, String reason) {
        if (!value) throw new AssertionError(reason);
    }

    public static void main(String[] args) {
        String pkg = SmartVentNoticePolicy.PACKAGE;
        String tag = SmartVentNoticePolicy.TAG;
        String text = SmartVentNoticePolicy.START_TEXT;
        check(SmartVentNoticePolicy.isStart(pkg, tag, 15, text), "confirmed OEM start");
        check(SmartVentNoticePolicy.isStart(pkg, tag, 15, new StringBuilder(text)), "CharSequence");
        check(!SmartVentNoticePolicy.isStart(null, tag, 15, text), "missing package");
        check(!SmartVentNoticePolicy.isStart("android", tag, 15, text), "different package");
        check(!SmartVentNoticePolicy.isStart(pkg, "DATCService", 15, text), "tunnel tag");
        check(!SmartVentNoticePolicy.isStart(pkg, tag, 0, text), "different id");
        check(!SmartVentNoticePolicy.isStart(pkg, tag, 15, null), "missing text");
        check(!SmartVentNoticePolicy.isStart(pkg, tag, 15, text + " "), "modified text");
        check(!SmartVentNoticePolicy.isStart(pkg, tag, 15, "공기청정모드가 실행되었습니다."), "air cleaning differs");
        check(!SmartVentNoticePolicy.isStart(pkg, tag, 15, "지능형 공기 순환이 종료되었습니다."), "unverified stop");
        System.out.println("SmartVentNoticePolicy tests passed");
    }
}
