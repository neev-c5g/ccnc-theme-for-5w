package dev.neev.ccnc_media;

/** Short, bounded period for showing non-clickable controls while stock loads. */
final class MapButtonPending {
    private final long duration;
    private long deadline=-1;
    MapButtonPending(long duration){this.duration=duration;}
    void start(long now){deadline=now+duration;}
    void clear(){deadline=-1;}
    boolean active(long now){return deadline>=0&&now<deadline;}
}
