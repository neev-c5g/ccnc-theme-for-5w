package dev.neev.ccnc_media;

/** Conservative decision rules; unknown text, expired requests and newer stock OSDs pass through. */
final class AirNoticeGate {
    static final String TEXT="쾌적한 실내 환경을 위해 외부 공기를 차단합니다.";
    static boolean matches(int type,String text){return type==0 && TEXT.equals(text);}
    static boolean suppress(long expected,long reply,long started,long now,long deadline,long before,long current,boolean enabled){
        return enabled && expected>0 && expected==reply && now>=started && now<deadline && before==current;
    }
    private AirNoticeGate(){}
}
