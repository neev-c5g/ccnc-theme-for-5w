package kr.blackr.split.hook;

import android.content.Context;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.ResultReceiver;
import android.os.SystemClock;

public final class BluetoothNoticeHostTest {
    static void require(boolean value,String why){if(!value)throw new AssertionError(why);}
    static final class Reply extends ResultReceiver {
        int calls,last=-1;byte[] nonce;
        Reply(){super(null);}
        @Override protected void onReceiveResult(int code,Bundle b){calls++;last=code;nonce=b.getByteArray("nonce");}
    }
    static byte[] nonce(int id){byte[] value=new byte[16];value[0]=(byte)id;return value;}
    static Bundle request(int id,String event,long expiry,Reply reply){Bundle b=new Bundle();b.putByteArray("nonce",nonce(id));b.putString("event",event);b.putLong("expires",expiry);b.putParcelable("reply",reply);return b;}
    static Bundle cancellation(int id){Bundle b=new Bundle();b.putByteArray("nonce",nonce(id));return b;}
    static final class Source implements BluetoothNoticeHost.Evidence {
        boolean permitted=true;
        BluetoothConnectionNotice.Layout layout=new BluetoothConnectionNotice.Layout(0,635,true,false);
        public BluetoothNoticeHost.State snapshot(){return new BluetoothNoticeHost.State(permitted,layout);}
    }
    public static void main(String[] args){
        SystemClock.now=1000;Handler ui=new Handler(),worker=new Handler();
        BluetoothConnectionNoticeTest.Window windows=new BluetoothConnectionNoticeTest.Window();
        BluetoothConnectionNotice notice=new BluetoothConnectionNotice(new Context(),ui,windows);
        Source evidence=new Source();BluetoothNoticeHost host=new BluetoothNoticeHost(1000,ui,worker,evidence,notice);
        Reply wrongUid=new Reply();Binder.setCallingUidForTest(1001);host.send(1,request(1,"A2DP_CONNECTED",2500,wrongUid));ui.drain();worker.drain();
        require(windows.current==null && wrongUid.calls==0,"foreign UID cannot trigger or get response");
        Binder.setCallingUidForTest(1000);Reply audio=new Reply();host.send(1,request(2,"A2DP_DISCONNECTED",2500,audio));ui.drain();
        require(windows.current!=null && audio.calls==0,"event opens but does not acknowledge before frame");
        windows.card().drawForTest();ui.drain();require(audio.calls==0,"reply is off UI thread");worker.drain();
        require(audio.calls==1 && audio.last==1 && java.util.Arrays.equals(audio.nonce,nonce(2)),"matching nonce ACK after draw");
        host.send(2,cancellation(99));ui.drain();require(windows.current!=null,"different nonce cannot cancel");
        Binder.setCallingUidForTest(1001);host.send(2,cancellation(2));ui.drain();require(windows.current!=null,"foreign caller cannot cancel");
        Binder.setCallingUidForTest(1000);host.send(2,cancellation(2));ui.drain();require(windows.current==null,"same nonce cancels");
        Reply invalid=new Reply();host.send(1,request(3,"INVENTED_EVENT",2500,invalid));worker.drain();require(invalid.last==0 && windows.current==null,"unknown event fails closed");
        Reply stale=new Reply();host.send(1,request(4,"HFP_CONNECTED",1000,stale));worker.drain();require(stale.last==0 && windows.current==null,"expired event fails closed");
        Reply cancelled=new Reply();host.send(1,request(5,"DEVICE_CONNECTED",2500,cancelled));host.send(2,cancellation(5));ui.drain();worker.drain();
        require(cancelled.last==0 && windows.current==null,"cancel before queued UI start prevents late popup");
        Reply priority=new Reply();evidence.permitted=false;host.send(1,request(6,"COMBINED_DISCONNECTED",2500,priority));ui.drain();worker.drain();
        require(priority.last==0 && windows.current==null,"unknown priority keeps stock");
        evidence.permitted=true;Reply pending=new Reply();host.send(1,request(7,"AUDIO_CONNECTED",2500,pending));ui.drain();require(windows.current!=null,"pending shown");
        evidence.permitted=false;host.validate();worker.drain();require(pending.last==0 && windows.current==null,"priority change fails pending event");
        evidence.permitted=true;Reply replay=new Reply();host.send(1,request(7,"AUDIO_CONNECTED",2500,replay));worker.drain();require(replay.last==0 && windows.current==null,"nonce replay rejected");
        require(BluetoothNoticeEvent.parse("AUDIO_CONNECTED").kind==BluetoothNoticeMessage.Kind.AUDIO,"audio mapping");
        require(BluetoothNoticeEvent.parse("HFP_DISCONNECTED").kind==BluetoothNoticeMessage.Kind.HANDS_FREE,"hfp mapping");
        require(BluetoothNoticeEvent.parse("COMBINED_CONNECTED").kind==BluetoothNoticeMessage.Kind.COMBINED,"combined mapping");
        require(BluetoothNoticeEvent.parse("DEVICE_DISCONNECTED").kind==BluetoothNoticeMessage.Kind.DEVICE,"device mapping");
        String[] names={"A2DP_CONNECTED","A2DP_DISCONNECTED","AUDIO_CONNECTED","AUDIO_DISCONNECTED",
                "HFP_CONNECTED","HFP_DISCONNECTED","COMBINED_CONNECTED","COMBINED_DISCONNECTED",
                "DEVICE_CONNECTED","DEVICE_DISCONNECTED"};
        for(int i=0;i<names.length;i++){
            BluetoothNoticeEvent value=BluetoothNoticeEvent.parse(names[i]);
            require(value!=null && value.connected==(i%2==0),"mapping "+names[i]);
        }
        Reply disabledAir=new Reply();Binder.setCallingUidForTest(1000);
        host.send(1,request(20,"TUNNEL",2500,disabledAir));worker.drain();
        require(disabledAir.last==0 && windows.current==null,"air events require explicit enablement");
        BluetoothNoticeHost combined=new BluetoothNoticeHost(1000,1002,ui,worker,evidence,notice);
        ResultReceiver airEndpoint=combined.airEndpoint();
        Reply wrongSource=new Reply();combined.send(1,request(21,"TUNNEL",2500,wrongSource));worker.drain();
        require(wrongSource.last==0 && windows.current==null,"bluetooth capability cannot submit air event");
        Binder.setCallingUidForTest(1002);Reply wrongBluetooth=new Reply();
        airEndpoint.send(1,request(22,"AUDIO_CONNECTED",2500,wrongBluetooth));worker.drain();
        require(wrongBluetooth.last==0 && windows.current==null,"air capability cannot submit bluetooth event");
        Reply air=new Reply();airEndpoint.send(1,request(23,"TUNNEL",2500,air));ui.drain();
        require(windows.current!=null && air.calls==0,"air card waits for draw");
        windows.card().drawForTest();ui.drain();worker.drain();
        require(air.last==1 && java.util.Arrays.equals(air.nonce,nonce(23)),"air frame acknowledged with nonce");
        combined.clear();
        Reply badAir=new Reply();airEndpoint.send(1,request(24,"SMART_VENT_STOP",2500,badAir));worker.drain();
        require(badAir.last==0 && windows.current==null,"unverified air event is rejected");
        BluetoothNoticeHost sameUid=new BluetoothNoticeHost(1000,1000,ui,worker,evidence,notice);
        Binder.setCallingUidForTest(1000);Reply shared=new Reply();
        sameUid.send(1,request(25,"SMART_VENT",2500,shared));worker.drain();
        require(shared.last==0 && windows.current==null,"shared UID cannot use Bluetooth capability to post air event");
        System.out.println("BluetoothNoticeHostTest passed");
    }
}
