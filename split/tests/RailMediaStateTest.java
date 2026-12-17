package kr.blackr.split.climate;

public final class RailMediaStateTest {
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    private static void expect(RailMediaState value, RailMediaState.Playback expected) {
        check(value.playback() == expected, "expected " + expected + ", got " + value.playback());
    }
    public static void main(String[] args) {
        RailMediaState state = new RailMediaState();
        expect(state, RailMediaState.Playback.UNKNOWN);
        state.source(115, false);
        state.update(115, RailMediaState.Playback.PLAYING);
        expect(state, RailMediaState.Playback.PLAYING);
        state.source(115, false); // periodic source observation must not erase feedback
        expect(state, RailMediaState.Playback.PLAYING);
        state.update(115, RailMediaState.Playback.PAUSED);
        expect(state, RailMediaState.Playback.PAUSED);
        state.source(54, false);
        expect(state, RailMediaState.Playback.UNKNOWN);
        state.update(115, RailMediaState.Playback.PLAYING); // stale CarPlay callback
        expect(state, RailMediaState.Playback.UNKNOWN);
        state.update(54, RailMediaState.Playback.PLAYING);
        expect(state, RailMediaState.Playback.PLAYING);
        state.source(54, true);
        expect(state, RailMediaState.Playback.UNKNOWN);
        state.update(54, RailMediaState.Playback.PAUSED);
        expect(state, RailMediaState.Playback.UNKNOWN);
        state.source(54, false);
        state.update(54, RailMediaState.Playback.PAUSED);
        state.unavailable();
        expect(state, RailMediaState.Playback.UNKNOWN);
        System.out.println("RailMediaStateTest passed");
    }
}
