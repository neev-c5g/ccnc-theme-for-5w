package kr.blackr.split.core;

public final class ClimateRailRestoreTest {
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
    public static void main(String[] args) {
        ClimateRailRestore s = new ClimateRailRestore();
        long a=s.capture(100, 0, true); check(a>0);
        check(s.observe(a, 110, 0, false) == null);
        s.openedOwned(a); s.closeRequested(a, 115);
        check(s.observe(a, 120, 1, false) == null);
        check(Boolean.TRUE.equals(s.observe(a, 130, 0, false)));
        check(s.observe(a, 140, 0, false) == null);
        long b=s.capture(200, 0, false); check(b>0); s.closeRequested(b, 205);
        check(s.observe(b, 210, 0, false) == null);
        s.openedOwned(b); check(s.observe(b, 220, 1, false) == null);
        check(Boolean.FALSE.equals(s.observe(b, 230, 0, false)));
        check(s.capture(300, 1, true)<0);
        long c=s.capture(400, 0, true); s.openedOwned(c); s.closeRequested(c, 405); s.cancel();
        check(s.observe(c, 410, 0, false) == null);
        long d=s.capture(500, 0, true); s.openedOwned(d); s.closeRequested(d, 505);
        check(s.observe(d, 510, 0, true) == null);
        long e=s.capture(600, 0, true); s.openedOwned(e); s.closeRequested(e, 600);
        check(s.observe(e, 601, -1, false) == null);
        long f=s.capture(700, 0, true); s.openedOwned(f); s.closeRequested(f, 700);
        check(s.observe(f, 10701, 0, false) == null);
        long g=s.capture(12000, 0, true); s.cancel();
        long h=s.capture(12100, 0, false); s.openedOwned(g); s.closeRequested(g, 12010);
        check(s.observe(g, 12110, 0, false)==null);
        check(s.observe(h, 12120, 0, false)==null);
        s.openedOwned(h); s.closeRequested(h, 12125);
        check(Boolean.FALSE.equals(s.observe(h, 12130, 0, false)));
        long i=s.capture(20000, 0, true); s.openedOwned(i);
        check(s.observe(i, 100000, 1, false)==null); // long-lived popup is valid
        s.closeRequested(i, 100010);
        check(Boolean.TRUE.equals(s.observe(i, 100020, 0, false)));
        long j=s.capture(110000, 0, true); s.openedOwned(j); s.closeRequested(j, 110100);
        s.reopened(j);
        check(s.observe(j, 150000, 1, false)==null);
        s.closeRequested(j, 150010);
        check(Boolean.TRUE.equals(s.observe(j, 150020, 0, false)));
        // A prior session cannot cancel close for a later session.
        long k=s.capture(160000, 0, false); s.openedOwned(k); s.closeRequested(k, 160100);
        s.reopened(j);
        check(Boolean.FALSE.equals(s.observe(k,160200,0,false)));
        System.out.println("ClimateRailRestoreTest passed");
    }
}
