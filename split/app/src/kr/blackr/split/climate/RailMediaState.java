package kr.blackr.split.climate;

/** Playback feedback for the optional climate-rail media control. */
public final class RailMediaState {
    public enum Playback { UNKNOWN, PLAYING, PAUSED }
    private int source = -1;
    private Playback playback = Playback.UNKNOWN;

    /** A source change or media-off invalidates the previous source's state. */
    public void source(int mode, boolean off) {
        int next = off ? -1 : mode;
        if (next != source || next < 0) playback = Playback.UNKNOWN;
        source = next;
    }

    /** Ignore delayed callbacks from a source that is no longer selected. */
    public void update(int mode, Playback next) {
        if (source >= 0 && mode == source) playback = next == null ? Playback.UNKNOWN : next;
    }

    public void unavailable() { playback = Playback.UNKNOWN; }
    public Playback playback() { return playback; }
}
