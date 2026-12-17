package dev.neev.ccnc_media;

/** Classification only; callers must independently authenticate the originating process. */
final class RightNoticeEvent {
    enum Kind {
        BLUETOOTH, TUNNEL, TUNNEL_WINDOWS, AIR_BLOCK, AIR_BLOCK_WINDOWS, WASHER, SMART_VENT
    }
    static final String SMART_VENT_TEXT="지능형 공기 순환이 시작됩니다.";
    final Kind kind;
    final BluetoothConnectionEvents.Event bluetooth;

    private RightNoticeEvent(Kind kind, BluetoothConnectionEvents.Event bluetooth){
        this.kind=kind;this.bluetooth=bluetooth;
    }

    /** expectedId is the ID resolved from the inspected Bluetooth APK, not a constant guess. */
    static RightNoticeEvent bluetooth(String tag,int id,int expectedId,BluetoothConnectionEvents.Event event){
        if(!"BT_SETTINGS_OSD".equals(tag) || expectedId<=0 || id!=expectedId || event==null)return null;
        return new RightNoticeEvent(Kind.BLUETOOTH,event);
    }

    static RightNoticeEvent datc(String tag,int id,CharSequence text){
        if(!DatcAirNoticePolicy.supports(tag,id,text))return null;
        switch(DatcAirNoticePolicy.category(text)){
            case 1:return new RightNoticeEvent(Kind.TUNNEL,null);
            case 2:return new RightNoticeEvent(Kind.TUNNEL_WINDOWS,null);
            case 4:return new RightNoticeEvent(Kind.AIR_BLOCK,null);
            case 5:return new RightNoticeEvent(Kind.AIR_BLOCK_WINDOWS,null);
            case 6:return new RightNoticeEvent(Kind.WASHER,null);
            default:return null;
        }
    }

    static RightNoticeEvent smartVent(String tag,int id,CharSequence text){
        if(!"ClimateNotification_SmartVent".equals(tag) || id!=15 || text==null
                || !SMART_VENT_TEXT.contentEquals(text))return null;
        return new RightNoticeEvent(Kind.SMART_VENT,null);
    }
}
