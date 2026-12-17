package splitmedia;

/** Fail closed when media source, AV power or observation freshness is unknown. */
public final class FeedLifecycle {
    public static final long MAX_AGE_MS=2500;
    private FeedLifecycle() {}
    public static boolean shouldRun(boolean selected,int mode,Boolean avDisabled,long now,long sampledAt) {
        return selected && mode==54 && Boolean.FALSE.equals(avDisabled)
                && sampledAt>=0 && now>=sampledAt && now-sampledAt<=MAX_AGE_MS;
    }
}
