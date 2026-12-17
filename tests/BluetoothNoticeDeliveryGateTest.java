package dev.neev.ccnc_media;

public final class BluetoothNoticeDeliveryGateTest {
    private static void require(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        BluetoothNoticeDeliveryGate g=new BluetoothNoticeDeliveryGate();
        BluetoothConnectionEvents.Event a=BluetoothConnectionEvents.Event.A2DP_CONNECTED;
        BluetoothConnectionEvents.Event alias=BluetoothConnectionEvents.Event.AUDIO_CONNECTED;
        BluetoothConnectionEvents.Event off=BluetoothConnectionEvents.Event.A2DP_DISCONNECTED;
        require(g.begin(a,100,false,1).action==BluetoothNoticeDeliveryGate.Action.KEEP_STOCK);
        require(g.begin(null,100,true,1).action==BluetoothNoticeDeliveryGate.Action.KEEP_STOCK);
        BluetoothNoticeDeliveryGate.Decision first=g.begin(a,100,true,1);
        require(first.action==BluetoothNoticeDeliveryGate.Action.REQUEST && first.token>0);
        require(g.begin(off,101,true,1).action==BluetoothNoticeDeliveryGate.Action.KEEP_STOCK);
        require(g.resolve(first.token,150,true,1)==BluetoothNoticeDeliveryGate.Action.ACCEPT);
        require(g.begin(alias,151,true,2).action==BluetoothNoticeDeliveryGate.Action.SUPPRESS_DUPLICATE);
        require(g.begin(alias,151,false,2).action==BluetoothNoticeDeliveryGate.Action.KEEP_STOCK);
        BluetoothNoticeDeliveryGate.Decision opposite=g.begin(off,151,true,2);
        require(opposite.action==BluetoothNoticeDeliveryGate.Action.REQUEST);
        require(g.resolve(first.token,200,true,2)==BluetoothNoticeDeliveryGate.Action.SUPERSEDED);
        require(g.resolve(opposite.token,1652,true,2)==BluetoothNoticeDeliveryGate.Action.RESTORE);
        BluetoothNoticeDeliveryGate.Decision failed=g.begin(off,1750,true,3);
        require(g.resolve(failed.token,1751,false,3)==BluetoothNoticeDeliveryGate.Action.RESTORE);
        BluetoothNoticeDeliveryGate.Decision replaced=g.begin(off,1800,true,4);
        require(g.resolve(replaced.token,1801,false,5)==BluetoothNoticeDeliveryGate.Action.SUPERSEDED);
        BluetoothNoticeDeliveryGate.Decision late=g.begin(off,2000,true,6);
        require(g.resolve(late.token,3501,true,6)==BluetoothNoticeDeliveryGate.Action.RESTORE);
        require(g.begin(a,Long.MAX_VALUE,true,6).action==BluetoothNoticeDeliveryGate.Action.KEEP_STOCK);
        BluetoothNoticeDeliveryGate h=new BluetoothNoticeDeliveryGate();
        BluetoothNoticeDeliveryGate.Decision good=h.begin(a,100,true,1);
        require(h.resolve(good.token,101,true,1)==BluetoothNoticeDeliveryGate.Action.ACCEPT);
        require(h.begin(off,102,false,2).action==BluetoothNoticeDeliveryGate.Action.KEEP_STOCK);
        BluetoothNoticeDeliveryGate.Decision reconnect=h.begin(a,103,true,3);
        require(reconnect.action==BluetoothNoticeDeliveryGate.Action.REQUEST);
        require(h.resolve(reconnect.token,102,true,3)==BluetoothNoticeDeliveryGate.Action.RESTORE);
        System.out.println("Bluetooth notice delivery gate passed");
    }
}
