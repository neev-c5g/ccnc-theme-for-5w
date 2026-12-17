package splitmedia;

/** Immutable snapshot; unknown playback and position remain explicitly unknown. */
public final class MediaSnapshot {
    public enum Playback { UNKNOWN, PLAYING, PAUSED }
    public final int mode;
    public final String title, artist;
    public final Playback playback;
    public final long positionMs, durationMs, generation;
    public MediaSnapshot(int mode, String title, String artist, Playback playback,
                         long positionMs, long durationMs, long generation) {
        this.mode=mode; this.title=safeText(title); this.artist=safeText(artist);
        this.playback=playback==null ? Playback.UNKNOWN : playback;
        this.durationMs=durationMs>0 ? durationMs : -1;
        this.positionMs=this.durationMs>0 && positionMs>=0 && positionMs<=this.durationMs ? positionMs : -1;
        this.generation=generation;
    }
    private static String safeText(String s) {
        if (s==null) return null;
        String result=s.trim();
        return result.length()==0 || result.length()>256 ? null : result;
    }
}
