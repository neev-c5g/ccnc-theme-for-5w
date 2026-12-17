package kr.blackr.split.voice;

/** Plain-text helpers for the voice answer page (unit tested). */
public final class VoiceAnswerText {
    private VoiceAnswerText(){}
    public static String categoryTitle(String category){
        if(category==null)return "음성 답변";
        switch(category){
            case "weather":return "날씨";
            case "lotto":return "로또";
            case "date":return "날짜";
            case "time":return "시간";
            case "stock":return "주식";
            case "market":return "시세";
            case "sports":return "스포츠";
            default:return "음성 답변";
        }
    }
    public static String footer(String provider,long ageMs){
        String age=ageMs<60000?"방금":ageMs<3600000?(ageMs/60000)+"분 전":(ageMs/3600000)+"시간 전";
        return provider==null||provider.isEmpty()?"카카오 i · "+age:provider+" · "+age;
    }
}
