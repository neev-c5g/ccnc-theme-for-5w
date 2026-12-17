package splitmedia;

/** Serial update model; explicit has flags distinguish omitted values from clearing. */
public final class MediaState {
    private int mode = Integer.MIN_VALUE;
    private String title, artist;
    private MediaSnapshot.Playback playback=MediaSnapshot.Playback.UNKNOWN;
    private long position=-1, duration=-1, generation;
    public MediaSnapshot reset(int source) {
        mode=source;title=null;artist=null;playback=MediaSnapshot.Playback.UNKNOWN;position=-1;duration=-1;generation++;
        return new MediaSnapshot(mode,title,artist,playback,position,duration,generation);
    }
    public MediaSnapshot update(int source, boolean hasTitle, String nextTitle,
            boolean hasArtist, String nextArtist, boolean hasPlayback, MediaSnapshot.Playback nextPlayback,
            boolean hasPosition, long nextPosition, boolean hasDuration, long nextDuration) {
        if(mode!=source){mode=source; title=null;artist=null;playback=MediaSnapshot.Playback.UNKNOWN;position=-1;duration=-1;generation++;}
        boolean streaming=source==131 || source==132;
        if(hasTitle && !(title==null ? nextTitle==null : title.equals(nextTitle))) {
            title=nextTitle;artist=null;position=-1;duration=-1;generation++;
            if(streaming)playback=MediaSnapshot.Playback.UNKNOWN;
        }
        if(hasArtist)artist=nextArtist;
        if(hasPlayback)playback=nextPlayback==null?MediaSnapshot.Playback.UNKNOWN:nextPlayback;
        if(streaming && !hasPlayback && hasPosition && title!=null && !title.isEmpty()
                && position>=0 && nextPosition>position)
            playback=MediaSnapshot.Playback.PLAYING;
        if(hasPosition)position=nextPosition;
        if(hasDuration)duration=nextDuration;
        return new MediaSnapshot(mode,title,artist,playback,position,duration,generation);
    }
}
