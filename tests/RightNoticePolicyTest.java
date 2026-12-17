package dev.neev.ccnc_media;

public final class RightNoticePolicyTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        RightNoticeEvent bt=RightNoticeEvent.bluetooth("BT_SETTINGS_OSD",77,77,BluetoothConnectionEvents.Event.AUDIO_CONNECTED);
        check(bt!=null && bt.kind==RightNoticeEvent.Kind.BLUETOOTH,"verified Bluetooth event");
        check(RightNoticeEvent.bluetooth("BT_SETTINGS_OSD",77,78,BluetoothConnectionEvents.Event.AUDIO_CONNECTED)==null,"Bluetooth ID mismatch");
        check(RightNoticeEvent.bluetooth("other",77,77,BluetoothConnectionEvents.Event.AUDIO_CONNECTED)==null,"Bluetooth tag mismatch");
        check(RightNoticeEvent.bluetooth("BT_SETTINGS_OSD",77,77,null)==null,"unknown Bluetooth event");
        String[] datc={DatcAirNoticePolicy.TUNNEL,DatcAirNoticePolicy.TUNNEL_WINDOWS,DatcAirNoticePolicy.AIR_BLOCK,DatcAirNoticePolicy.AIR_BLOCK_WINDOWS,DatcAirNoticePolicy.WASHER};
        RightNoticeEvent.Kind[] kinds={RightNoticeEvent.Kind.TUNNEL,RightNoticeEvent.Kind.TUNNEL_WINDOWS,RightNoticeEvent.Kind.AIR_BLOCK,RightNoticeEvent.Kind.AIR_BLOCK_WINDOWS,RightNoticeEvent.Kind.WASHER};
        for(int i=0;i<datc.length;i++){
            check(RightNoticeEvent.datc("DATCService",0,datc[i]).kind==kinds[i],"DATC mapping");
            check(RightNoticeEvent.datc("DATCService",1,datc[i])==null,"DATC wrong ID");
            check(RightNoticeEvent.datc("DATCService",0,datc[i]+" ")==null,"DATC near match");
        }
        check(RightNoticeEvent.datc("other",0,datc[0])==null,"DATC wrong tag");
        RightNoticeEvent smart=RightNoticeEvent.smartVent("ClimateNotification_SmartVent",15,RightNoticeEvent.SMART_VENT_TEXT);
        check(smart!=null && smart.kind==RightNoticeEvent.Kind.SMART_VENT,"smart ventilation");
        check(RightNoticeEvent.smartVent("ClimateNotification_SmartVent",15,"지능형 공기 순환이 종료됩니다.")==null,"do not invent end notice");
        check(RightNoticeEvent.smartVent("ClimateNotification_SmartVent",16,RightNoticeEvent.SMART_VENT_TEXT)==null,"smart ID mismatch");
        check(RightNoticeEvent.smartVent("other",15,RightNoticeEvent.SMART_VENT_TEXT)==null,"smart tag mismatch");
        RightNoticeDelivery d=new RightNoticeDelivery();
        check(d.begin(smart,false,true,100,1).action==RightNoticeDelivery.Action.KEEP_STOCK,"unverified sender");
        check(d.begin(smart,true,false,100,1).action==RightNoticeDelivery.Action.KEEP_STOCK,"missing host");
        check(d.begin(smart,true,true,Long.MAX_VALUE,1).action==RightNoticeDelivery.Action.KEEP_STOCK,"deadline overflow");
        RightNoticeDelivery.Decision first=d.begin(smart,true,true,100,1);
        check(first.action==RightNoticeDelivery.Action.REQUEST && first.deadline==1600,"request");
        check(d.begin(smart,true,true,101,2).action==RightNoticeDelivery.Action.KEEP_STOCK,"concurrent stock preserved");
        check(d.resolve(first.token,1599,true,1)==RightNoticeDelivery.Action.ACCEPT,"drawn ack");
        check(d.resolve(first.token,1599,true,1)==RightNoticeDelivery.Action.SUPERSEDED,"replay ack rejected");
        RightNoticeDelivery.Decision timeout=d.begin(smart,true,true,2000,3);
        check(d.resolve(timeout.token,3500,true,3)==RightNoticeDelivery.Action.RESTORE,"late ack restores original");
        RightNoticeDelivery.Decision fail=d.begin(smart,true,true,3600,4);
        check(d.resolve(fail.token,3601,false,4)==RightNoticeDelivery.Action.RESTORE,"failure restores original");
        RightNoticeDelivery.Decision replaced=d.begin(smart,true,true,3700,5);
        check(d.resolve(replaced.token,3701,false,6)==RightNoticeDelivery.Action.SUPERSEDED,"do not overwrite newer stock");
        RightNoticeDelivery.Decision backwards=d.begin(smart,true,true,4000,7);
        check(d.resolve(backwards.token,3999,true,7)==RightNoticeDelivery.Action.RESTORE,"clock anomaly");
        System.out.println("RightNoticePolicyTest passed");
    }
}
