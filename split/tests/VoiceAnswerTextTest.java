package kr.blackr.split.voice;

public final class VoiceAnswerTextTest {
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    public static void main(String[] a){
        check("날씨".equals(VoiceAnswerText.categoryTitle("weather")),"weather title");
        check("음성 답변".equals(VoiceAnswerText.categoryTitle(null)),"null title");
        check("음성 답변".equals(VoiceAnswerText.categoryTitle("image")),"image title");
        check("카카오 i · 방금".equals(VoiceAnswerText.footer("",5000)),"footer now");
        check("케이웨더 · 3분 전".equals(VoiceAnswerText.footer("케이웨더",3*60000+10)),"footer minutes");
        check("카카오 i · 2시간 전".equals(VoiceAnswerText.footer(null,2*3600000L)),"footer hours");
        check("북".equals(kr.blackr.split.compass.CompassText.direction(0)),"north");
        check("북".equals(kr.blackr.split.compass.CompassText.direction(350)),"north 350");
        check("동".equals(kr.blackr.split.compass.CompassText.direction(90)),"east");
        check("남서".equals(kr.blackr.split.compass.CompassText.direction(225)),"south west");
        check("북서".equals(kr.blackr.split.compass.CompassText.direction(-45)),"negative");
        System.out.println("VoiceAnswerTextTest passed");
    }
}
