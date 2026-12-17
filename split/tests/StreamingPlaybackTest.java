package splitmedia;

import android.content.Intent;

public final class StreamingPlaybackTest {
    private static void expect(MediaSnapshot value, MediaSnapshot.Playback expected) {
        if (value == null || value.playback != expected) throw new AssertionError(expected);
    }
    public static void main(String[] args) {
        for (int mode : new int[]{131,132}) {
            String action = mode==131 ? "com.hkmc.genie_music.widgetupdate" : "com.hkmc.melon_music.widgetupdate";
            StockMediaAdapter adapter = new StockMediaAdapter();
            adapter.reset(mode);
            expect(adapter.readDisplayUpdate(mode,new Intent(action).put("filename","First").put("playstate",0)
                    .put("audio_current_time",1000L)),MediaSnapshot.Playback.PAUSED);
            expect(adapter.streaming(mode,"First",null,-1,2000,-1),MediaSnapshot.Playback.PLAYING);
            expect(adapter.readDisplayUpdate(mode,new Intent(action).put("filename","Second")),MediaSnapshot.Playback.UNKNOWN);
            expect(adapter.streaming(mode,"Second",null,1,0,60000),MediaSnapshot.Playback.PLAYING);
            expect(adapter.readDisplayUpdate(mode,new Intent(action).put("playstate",0)),MediaSnapshot.Playback.PAUSED);
            expect(adapter.readDisplayUpdate(mode,new Intent(action).put("playstate",42)),MediaSnapshot.Playback.UNKNOWN);
        }
    }
}
