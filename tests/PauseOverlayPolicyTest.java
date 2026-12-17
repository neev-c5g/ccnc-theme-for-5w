package dev.neev.ccnc_media;
public final class PauseOverlayPolicyTest {
 public static void main(String[] args){
  if(!PauseOverlayPolicy.isPartialCarPlayState(115,-1)||PauseOverlayPolicy.isPartialCarPlayState(115,2)||PauseOverlayPolicy.isPartialCarPlayState(116,-1))throw new AssertionError("CarPlay partial state");
  for(String s:new String[]{null,"","  ","타이틀 정보 없음"," 재생 정보 없음 ","제목 정보 없음","곡 정보 없음","Media Off","Apple CarPlay 실행 중..."})if(PauseOverlayPolicy.hasTrack(s))throw new AssertionError("placeholder");
  if(!PauseOverlayPolicy.hasTrack("사랑")||!PauseOverlayPolicy.hasTrack("타이틀 정보 없음의 노래"))throw new AssertionError("real title");
  System.out.println("PASS: pause overlay requires an actual displayed title");
 }
}
