package dev.neev.ccnc_media;

/** Exact OEM messages only. Unknown notifications are never redirected. */
final class DatcAirNoticePolicy {
    static final String TUNNEL="터널에 진입하여 외부 공기를 차단합니다.";
    static final String TUNNEL_WINDOWS="터널에 진입하여 외부 공기를 차단합니다. 창문이 닫힙니다.";
    static final String AIR_BLOCK="쾌적한 실내 환경을 위해 외부 공기를 차단합니다.";
    static final String AIR_BLOCK_WINDOWS="쾌적한 실내 환경을 위해 창문을 닫고 외부 공기를 차단합니다.";
    static final String WASHER="와셔액 냄새 유입을 줄이기 위해 내부 공기 순환 모드로 전환합니다.";
    static int category(CharSequence text){
        if(text==null)return 0;String value=text.toString();
        if(TUNNEL.equals(value))return 1;if(TUNNEL_WINDOWS.equals(value))return 2;
        if(AIR_BLOCK.equals(value))return 4;
        if(AIR_BLOCK_WINDOWS.equals(value))return 5;if(WASHER.equals(value))return 6;return 0;
    }
    static boolean supports(String tag,int id,CharSequence text){
        return "DATCService".equals(tag)&&id==0&&category(text)!=0;
    }
    private DatcAirNoticePolicy(){}
}
