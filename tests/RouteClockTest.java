package dev.neev.ccnc_media;

public final class RouteClockTest {
    public static void main(String[] args) {
        check("오후 9 시 6 분", "9:06 PM");
        check("오전 12 시 01 분", "12:01 AM");
        check("18:00", "6:00 PM");
        check("0600", "6:00 AM");
        check("12:25 PM", "12:25 PM");
        check("25:80", "");
        check(null, "");
    }
    private static void check(String source, String expected) {
        if (!expected.equals(RouteClock.format(source))) throw new AssertionError(source);
    }
}
