package kr.blackr.split.hook;

import android.content.Context;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.EnumMap;

public final class StockNoticeHostTest {
    static void require(boolean value,String why){if(!value)throw new AssertionError(why);}
    static final class Window implements BluetoothConnectionNotice.WindowPort {
        View current;boolean touchable;int x,y,w,h;
        public boolean attach(View v){touchable=false;return place(v,1280,0,640,720);}
        public boolean attachTouchable(View v,int x,int y,int w,int h){touchable=true;return place(v,x,y,w,h);}
        private boolean place(View v,int x,int y,int w,int h){
            this.x=x;this.y=y;this.w=w;this.h=h;current=v;
            FrameLayout root=(FrameLayout)v;root.layout(0,0,w,h);root.setRectOriginForTest(x,y);
            View card=root.getChildAt(0);FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)card.getLayoutParams();
            card.layout(p.leftMargin,p.topMargin,p.leftMargin+p.width,p.topMargin+p.height);
            card.setRectOriginForTest(x+p.leftMargin,y+p.topMargin);
            return true;
        }
        public void remove(View v){if(current==v)current=null;}
        LinearLayout card(){return (LinearLayout)((FrameLayout)current).getChildAt(0);}
    }
    static final class Source implements StockNoticeHost.Evidence {
        boolean permitted=true;
        BluetoothConnectionNotice.Layout layout=new BluetoothConnectionNotice.Layout(76,635,true,false);
        public BluetoothNoticeHost.State snapshot(){return new BluetoothNoticeHost.State(permitted,layout);}
    }
    static byte[] nonce(int id){byte[] v=new byte[16];v[0]=(byte)id;return v;}
    static Bundle request(int id,String event,String text,long expiry,boolean autoOpen,BluetoothNoticeHostTest.Reply reply){
        Bundle b=new Bundle();b.putByteArray("nonce",nonce(id));b.putString("event",event);b.putString("text",text);
        b.putLong("expires",expiry);b.putBoolean("auto_open",autoOpen);b.putParcelable("reply",reply);return b;
    }
    static Bundle cancellation(int id){Bundle b=new Bundle();b.putByteArray("nonce",nonce(id));return b;}
    static String texts(View view){
        StringBuilder out=new StringBuilder();collect(view,out);return out.toString();
    }
    static void collect(View view,StringBuilder out){
        if(view instanceof TextView){out.append('[').append(((TextView)view).getText()).append(']');return;}
        if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;for(int i=0;i<g.getChildCount();i++)collect(g.getChildAt(i),out);}
    }
    static TextView button(LinearLayout card){
        View last=card.getChildAt(card.getChildCount()-1);
        return last instanceof TextView?(TextView)last:null;
    }
    public static void main(String[] args){
        SystemClock.now=1000;Handler ui=new Handler(),worker=new Handler();
        Window windows=new Window();
        BluetoothConnectionNotice notice=new BluetoothConnectionNotice(new Context(),ui,windows);
        Source evidence=new Source();
        EnumMap<StockNoticeKind,Integer> uids=new EnumMap<StockNoticeKind,Integer>(StockNoticeKind.class);
        uids.put(StockNoticeKind.CARPLAY_CONNECTED,1000);uids.put(StockNoticeKind.SMART_VENT,1010);uids.put(StockNoticeKind.DRIVER_MEMORY,1000);
        final int[] opened={0};
        StockNoticeHost host=new StockNoticeHost(uids,ui,worker,evidence,notice,()->opened[0]++);

        // Kind table matches the live vehicle posts.
        require(StockNoticeKind.match("com.daudio.app.dipo","carplay_connect_osd",1004)==StockNoticeKind.CARPLAY_CONNECTED,"carplay match");
        require(StockNoticeKind.match("com.daudio.app.dipo","carplay_osd_default",1000)==StockNoticeKind.CARPLAY_STATUS,"DiPO text OSD");
        require(StockNoticeKind.match("com.daudio.app.dipo","carplay_osd_default",1001)==null,"other DiPO id untouched");
        require("USB를 읽고 있습니다.".equals(StockNoticeKind.body(StockNoticeKind.CARPLAY_STATUS,"USB를 읽고 있습니다.",null)),"DiPO title message");
        require(StockNoticeKind.body(StockNoticeKind.CARPLAY_STATUS,"Apple CarPlay",null)==null,"DiPO app name alone keeps stock");
        require(StockNoticeKind.match("com.android.vehiclesettings","SmartIMSService",4472)==StockNoticeKind.DRIVER_MEMORY,"ims match");
        require(StockNoticeKind.match("com.android.vehiclesettings","SmartIMSService",2579)==StockNoticeKind.DRIVER_MEMORY,"ims id varies per message");
        require(StockNoticeKind.match("com.google.android.projection.sink","a",5017)==StockNoticeKind.ANDROID_AUTO_OSD,"android auto osd");
        require(StockNoticeKind.match("com.mobis.voicehandler","VR",0)==StockNoticeKind.VOICE_GUIDE,"voice guide");
        require("음성 안내 중입니다. 핸들의 [★] 버튼을 눌러 종료할 수 있습니다.".equals(StockNoticeKind.body(StockNoticeKind.VOICE_GUIDE,"음성 안내 중입니다. 핸들의 [★] 버튼을 눌러 종료할 수 있습니다.",null)),"voice guide text");
        require(StockNoticeKind.match("com.google.android.projection.sink","a",5001)==StockNoticeKind.ANDROID_AUTO_OSD,"android auto osd any id");
        require(StockNoticeKind.body(StockNoticeKind.ANDROID_AUTO_OSD,null,"Android Auto가 연결되었습니다.").contains("연결"),"android auto osd text");
        require(StockNoticeKind.body(StockNoticeKind.ANDROID_AUTO_OSD,null,null)==null,"android auto osd without text keeps stock");
        require(StockNoticeKind.match("com.android.btsettings","SmartIMSService",4472)==null,"package must match");
        require(StockNoticeKind.match("com.hkmc.telematics.service.apps.climate","ClimateNotification_SmartVent",15)==StockNoticeKind.SMART_VENT,"vent match");
        require(StockNoticeKind.match("com.android.btsettings","BT_SETTINGS_OSD",2131166120)==StockNoticeKind.BLUETOOTH,"bt any id");
        require(StockNoticeKind.match("com.android.btsettings","BT_SETTINGS_OSD",7)==StockNoticeKind.BLUETOOTH,"bt other id");
        require(StockNoticeKind.match("com.hkmc.bluetooth","PHONE_OSD",1002)==StockNoticeKind.PHONE,"phone text OSD");
        require(StockNoticeKind.match("com.hkmc.bluetooth","PHONE_OSD",1003)==null,"other phone OSD ids stay stock");
        require("iPhone".equals(StockNoticeKind.connectedText(" ")) && "iPhone".equals(StockNoticeKind.connectedText("iPhone")),"connected OSD text");
        require("iPhone".equals(StockNoticeKind.body(StockNoticeKind.CARPLAY_CONNECTED,null,"iPhone\nApple CarPlay가 연결되었습니다.")),"wireless body keeps device");
        require("Apple CarPlay가 연결되었습니다.".equals(StockNoticeKind.body(StockNoticeKind.CARPLAY_CONNECTED,"Apple CarPlay","Apple CarPlay가 연결되었습니다.")),"carplay body drops app-name title");
        require(StockNoticeKind.body(StockNoticeKind.CARPLAY_CONNECTED,"Apple CarPlay",null)==null,"empty carplay text keeps stock");
        require("설정 2로 변경합니다.".equals(StockNoticeKind.body(StockNoticeKind.DRIVER_MEMORY,null," 설정 2로 변경합니다. ")),"ims text trimmed");
        require("운전 위치 기억 장치\n작동 일시 정지되었습니다.".equals(StockNoticeKind.body(StockNoticeKind.DRIVER_MEMORY,"운전 위치 기억 장치","작동 일시 정지되었습니다.")),"title and text joined");
        StringBuilder huge=new StringBuilder();for(int i=0;i<400;i++)huge.append('가');
        require(StockNoticeKind.body(StockNoticeKind.SMART_VENT,null,huge).length()==StockNoticeKind.MAX_TEXT,"text length capped");

        // Wrong sender UID for the kind is ignored without reply.
        Binder.setCallingUidForTest(1000);BluetoothNoticeHostTest.Reply foreign=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(1,"SMART_VENT","지능형 공기 순환이 시작됩니다.",2500,false,foreign));ui.drain();worker.drain();
        require(windows.current==null && foreign.calls==0,"climate kind needs climate UID");

        // Car 2026-12-16 23:2x: voice start folds the split (1.0.34) while DiPO's Siri hint is coming up.
        // The geometry change (open 720 -> closed 635, rail gone) must keep the hint, before and after it draws.
        uids.put(StockNoticeKind.CARPLAY_VR_GUIDE,1000);
        StockNoticeHost siriHost=new StockNoticeHost(uids,ui,worker,evidence,notice,()->{});
        BluetoothConnectionNotice.Layout before=evidence.layout;
        evidence.layout=new BluetoothConnectionNotice.Layout(76,720,true,false);
        BluetoothNoticeHostTest.Reply siri=new BluetoothNoticeHostTest.Reply();
        siriHost.send(1,request(90,"CARPLAY_VR_GUIDE","음성인식 버튼을 길게 누르면 Siri가 실행됩니다.",SystemClock.now+1500,false,siri));ui.drain();
        require(windows.current!=null,"siri hint card shown");
        evidence.layout=new BluetoothConnectionNotice.Layout(0,635,true,false);siriHost.validate();ui.drain();worker.drain();
        require(windows.current!=null && siri.last!=0,"split folding before the draw keeps the siri hint");
        windows.card().drawForTest();ui.drain();worker.drain();
        require(siri.last==1,"siri hint acknowledged after the fold");
        evidence.layout=new BluetoothConnectionNotice.Layout(76,720,true,false);siriHost.validate();ui.drain();
        require(windows.current!=null,"split coming back keeps the drawn siri hint");
        evidence.permitted=false;siriHost.validate();ui.drain();
        require(windows.current==null,"reverse camera / call still closes it");
        evidence.permitted=true;evidence.layout=before;notice.clear();ui.queue.clear();ui.delayed.clear();worker.queue.clear();

        // CarPlay card: heading, stock text and a button in a card-sized touchable window.
        BluetoothNoticeHostTest.Reply carplay=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(2,"CARPLAY_CONNECTED","Apple CarPlay가 연결되었습니다.",2500,false,carplay));ui.drain();
        require(windows.current!=null && windows.touchable,"carplay card uses touchable window");
        require(windows.x==1304 && windows.y==26 && windows.w==640-76-48 && windows.h==BluetoothConnectionNotice.BANNER_HEIGHT,"top banner bounds "+windows.x+","+windows.y+","+windows.w+","+windows.h);
        require(windows.x>=1280 && windows.x+windows.w<=1920-76,"card window leaves the climate rail free");
        String shown=texts(windows.card());
        require(shown.contains("[Apple CarPlay 연결됨]") && shown.contains("[Apple CarPlay가 연결되었습니다.]") && shown.contains("[열기]"),"carplay card content: "+shown);
        require(carplay.calls==0,"no ACK before draw");
        windows.card().drawForTest();ui.drain();worker.drain();
        require(carplay.last==1,"drawn carplay card acknowledged");
        button(windows.card()).performClick();ui.drain();
        require(opened[0]==1 && windows.current==null,"button opens CarPlay and removes the card");

        // With auto-open the banner has no button; it still takes a swipe.
        BluetoothNoticeHostTest.Reply auto=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(3,"CARPLAY_CONNECTED","iPhone\nApple CarPlay가 연결되었습니다.",2500,true,auto));ui.drain();
        require(windows.current!=null && windows.touchable && !texts(windows.card()).contains("[열기]"),"auto-open banner has no button");
        windows.card().drawForTest();ui.drain();worker.drain();require(auto.last==1,"auto card acknowledged");
        // A short drag springs back; the card stays.
        LinearLayout swiped=windows.card();
        swiped.touchForTest(android.view.MotionEvent.obtainForTest(0,100));swiped.touchForTest(android.view.MotionEvent.obtainForTest(2,80));
        swiped.touchForTest(android.view.MotionEvent.obtainForTest(1,80));
        require(windows.current!=null && swiped.getTranslationY()==0f,"short drag springs back");
        // The sender cancels (CarPlay disconnected): card goes away.
        host.send(2,cancellation(3));ui.drain();require(windows.current==null,"sender cancel removes card");
        // Swipe up closes the banner upwards.
        BluetoothNoticeHostTest.Reply up=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(30,"DRIVER_MEMORY","설정 1로 변경합니다.",2500,false,up));ui.drain();
        windows.card().drawForTest();ui.drain();worker.drain();
        LinearLayout banner=windows.card();
        banner.touchForTest(android.view.MotionEvent.obtainForTest(0,100));banner.touchForTest(android.view.MotionEvent.obtainForTest(1,20));
        require(banner.getTranslationY()<0f,"swipe up moves the banner up");
        ui.runDelayedAllForTest();require(windows.current==null,"swipe up closes the banner");

        // Driver memory: passive card with stock text.
        BluetoothNoticeHostTest.Reply ims=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(4,"DRIVER_MEMORY","설정 2로 변경합니다.",2500,false,ims));ui.drain();
        require(windows.current!=null && windows.touchable && texts(windows.card()).contains("[설정 2로 변경합니다.]"),"ims banner (swipe-able)");
        windows.card().drawForTest();ui.drain();worker.drain();require(ims.last==1,"ims acknowledged");
        // An update replaces the previous card.
        BluetoothNoticeHostTest.Reply ims2=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(5,"DRIVER_MEMORY","운전 위치 기억 장치 작동이 일시 정지되었습니다.",2500,false,ims2));ui.drain();
        require(texts(windows.card()).contains("일시 정지"),"update replaces text");
        windows.card().drawForTest();ui.drain();worker.drain();require(ims2.last==1,"update acknowledged");
        host.clear();

        // Bluetooth connect right after CarPlay connect: folded, stock stays hidden, no second card.
        uids.put(StockNoticeKind.BLUETOOTH,1002);long savedClock=SystemClock.now;
        StockNoticeHost folding=new StockNoticeHost(uids,ui,worker,evidence,notice,()->{});
        Binder.setCallingUidForTest(1000);BluetoothNoticeHostTest.Reply cp=new BluetoothNoticeHostTest.Reply();
        folding.send(1,request(40,"CARPLAY_CONNECTED","Apple CarPlay가 연결되었습니다.",SystemClock.now+1500,false,cp));ui.drain();
        windows.card().drawForTest();ui.drain();worker.drain();require(cp.last==1,"carplay drawn");
        Binder.setCallingUidForTest(1002);BluetoothNoticeHostTest.Reply bt=new BluetoothNoticeHostTest.Reply();
        folding.send(1,request(41,"BLUETOOTH","iPhone이 연결되었습니다.",SystemClock.now+1500,false,bt));ui.drain();worker.drain();
        require(bt.last==1 && texts(windows.card()).contains("CarPlay"),"bluetooth folded into carplay card");
        SystemClock.now+=StockNoticeHost.CARPLAY_FOLD_MS+1;
        BluetoothNoticeHostTest.Reply bt2=new BluetoothNoticeHostTest.Reply();
        folding.send(1,request(42,"BLUETOOTH","iPhone이 연결되었습니다.",SystemClock.now+1500,false,bt2));ui.drain();
        require(texts(windows.card()).contains("iPhone이 연결되었습니다."),"later bluetooth card shown");
        windows.card().drawForTest();ui.drain();worker.drain();require(bt2.last==1,"later bluetooth drawn");
        folding.clear();Binder.setCallingUidForTest(1000);SystemClock.now=savedClock;

        // In-process connected OSD (split service call): card, then stock cancel removes it.
        final int[] fallbacks={0};
        host.showLocal(StockNoticeKind.CARPLAY_CONNECTED,StockNoticeKind.connectedText("iPhone"),false,()->fallbacks[0]++);
        require(windows.current!=null && texts(windows.card()).contains("[iPhone]") && texts(windows.card()).contains("[열기]"),"local carplay card");
        windows.card().drawForTest();ui.drain();worker.drain();
        require(fallbacks[0]==0,"drawn local card keeps stock hidden");
        host.clearLocal();require(windows.current==null,"stock cancel removes local card");
        evidence.permitted=false;
        host.showLocal(StockNoticeKind.CARPLAY_CONNECTED,StockNoticeKind.connectedText("iPhone"),false,()->fallbacks[0]++);ui.drain();worker.drain();ui.drain();
        require(fallbacks[0]==1 && windows.current==null,"blocked local card falls back to stock once");
        evidence.permitted=true;

        // Priority unknown (call, camera, stale config) keeps the stock notice.
        evidence.permitted=false;BluetoothNoticeHostTest.Reply blocked=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(6,"DRIVER_MEMORY","설정 1로 변경합니다.",2500,false,blocked));ui.drain();worker.drain();
        require(blocked.last==0 && windows.current==null,"blocked by priority");
        evidence.permitted=true;

        // Camera appears while the card is still waiting for its first frame.
        BluetoothNoticeHostTest.Reply pending=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(7,"DRIVER_MEMORY","설정 1로 변경합니다.",2500,false,pending));ui.drain();
        evidence.permitted=false;host.validate();worker.drain();
        require(pending.last==0 && windows.current==null,"priority change before ACK fails back to stock");
        evidence.permitted=true;

        // Replay, unknown events, empty text and stale requests.
        BluetoothNoticeHostTest.Reply replay=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(7,"DRIVER_MEMORY","x",2500,false,replay));worker.drain();require(replay.last==0,"nonce replay");
        BluetoothNoticeHostTest.Reply unknown=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(8,"MEDIA_OFF","x",2500,false,unknown));worker.drain();require(unknown.calls==0 && windows.current==null,"unknown kind ignored");
        BluetoothNoticeHostTest.Reply empty=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(9,"DRIVER_MEMORY","  ",2500,false,empty));worker.drain();require(empty.last==0 && windows.current==null,"empty text keeps stock");
        BluetoothNoticeHostTest.Reply stale=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(10,"DRIVER_MEMORY","x",1000,false,stale));worker.drain();require(stale.last==0,"expired request");
        BluetoothNoticeHostTest.Reply far=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(11,"DRIVER_MEMORY","x",9000,false,far));worker.drain();require(far.last==0,"overlong deadline");

        // Climate UID can post smart vent.
        Binder.setCallingUidForTest(1010);BluetoothNoticeHostTest.Reply vent=new BluetoothNoticeHostTest.Reply();
        host.send(1,request(12,"SMART_VENT","지능형 공기 순환이 시작됩니다.",2500,false,vent));ui.drain();
        require(windows.current!=null && texts(windows.card()).contains("지능형 공기 순환"),"vent card");
        windows.card().drawForTest();ui.drain();worker.drain();require(vent.last==1,"vent acknowledged");
        System.out.println("StockNoticeHostTest passed");
    }
}
