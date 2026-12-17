package dev.neev.ccnc_media;

/** Unknown or placeholder titles do not prove playback has paused. */
final class PauseOverlayPolicy {
 private PauseOverlayPolicy(){}
 static boolean isPartialCarPlayState(int mode,int state){return mode==115 && state==-1;}
 static boolean hasTrack(CharSequence text){
  if(text==null)return false;
  String title=text.toString().trim();
  if(title.isEmpty())return false;
  return !title.equals("타이틀 정보 없음")&&!title.equals("제목 정보 없음")&&!title.equals("재생 정보 없음")
    &&!title.equals("곡 정보 없음")&&!title.equals("노래 정보 없음")&&!title.equals("Media Off")
    &&!title.equals("Apple CarPlay 실행 중")&&!title.equals("Apple CarPlay 실행 중...")&&!title.equals("Apple CarPlay 실행 중…");
 }
}
