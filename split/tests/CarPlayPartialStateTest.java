package splitmedia;
import android.content.Intent;
public final class CarPlayPartialStateTest {
 public static void main(String[] args) {
  StockMediaAdapter a=new StockMediaAdapter(); a.reset(115);
  String action="com.hkmc.dipoaudio.widgetupdate";
  check(a.readDisplayUpdate(115,new Intent(action).put("playstate",2)),MediaSnapshot.Playback.PAUSED);
  check(a.readDisplayUpdate(115,new Intent(action).put("playstate",-1).put("audio_current_time",1000L)),MediaSnapshot.Playback.PAUSED);
  check(a.readDisplayUpdate(115,new Intent(action).put("playstate",1)),MediaSnapshot.Playback.PLAYING);
  check(a.readDisplayUpdate(115,new Intent(action).put("playstate",-1).put("filename","Track")),MediaSnapshot.Playback.PLAYING);
  check(a.readDisplayUpdate(115,new Intent(action).put("playstate",42)),MediaSnapshot.Playback.UNKNOWN);
 }
 private static void check(MediaSnapshot s,MediaSnapshot.Playback p){if(s==null||s.playback!=p)throw new AssertionError("expected "+p);}
}
