package dev.neev.ccnc_media;

public final class DatcAirNoticePolicyTest {
    private static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    public static void main(String[] args){
        for(String text:new String[]{DatcAirNoticePolicy.TUNNEL,DatcAirNoticePolicy.TUNNEL_WINDOWS,DatcAirNoticePolicy.AIR_BLOCK,DatcAirNoticePolicy.AIR_BLOCK_WINDOWS,DatcAirNoticePolicy.WASHER}){
            check(DatcAirNoticePolicy.supports("DATCService",0,text),"known OEM message");
            check(!DatcAirNoticePolicy.supports("DATCService",1,text),"different notification id");
            check(!DatcAirNoticePolicy.supports("other",0,text),"different sender tag");
            check(!DatcAirNoticePolicy.supports("DATCService",0,text+" "),"modified text");
        }
        check(!DatcAirNoticePolicy.supports("DATCService",0,null),"no text");
        check(!DatcAirNoticePolicy.supports("DATCService",0,"공기청정 모드를 켰습니다."),"separate air-cleaning event");
        check(!DatcAirNoticePolicy.supports("DATCService",0,SmartVentNoticePolicy.START_TEXT),"smart-vent uses the climate app tag");
        System.out.println("DatcAirNoticePolicy tests passed");
    }
}
