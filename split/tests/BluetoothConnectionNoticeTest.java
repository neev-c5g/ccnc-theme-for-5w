package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class BluetoothConnectionNoticeTest {
    static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
    static final class Window implements BluetoothConnectionNotice.WindowPort {
        View current; int attaches,removes; boolean fail;
        int x,y; public boolean attachTouchable(View v,int x,int y,int w,int h){this.x=x;this.y=y;return attach(v);}
        public boolean attach(View v){
            if(fail)return false;
            attaches++;current=v;
            FrameLayout root=(FrameLayout)v;root.layout(0,0,640,720);root.setRectOriginForTest(1280,0);
            View card=root.getChildAt(0);FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)card.getLayoutParams();
            card.layout(p.leftMargin,p.topMargin,p.leftMargin+p.width,p.topMargin+p.height);
            card.setRectOriginForTest(1280+p.leftMargin,p.topMargin);
            return true;
        }
        public void remove(View v){if(current==v){removes++;current=null;}}
        LinearLayout card(){return (LinearLayout)((FrameLayout)current).getChildAt(0);}
    }
    static final class Callback implements BluetoothConnectionNotice.Listener {
        int visible,unavailable;
        public void onVisible(){visible++;}
        public void onUnavailable(){unavailable++;}
    }
    static void rendered(Window window,Handler handler){window.card().drawForTest();handler.drain();}
    public static void main(String[] args){
        require("블루투스 오디오가 연결되었습니다.".equals(BluetoothNoticeMessage.text(BluetoothNoticeMessage.Kind.AUDIO,true)),"audio on");
        require("블루투스 오디오 연결이 해제되었습니다.".equals(BluetoothNoticeMessage.text(BluetoothNoticeMessage.Kind.AUDIO,false)),"audio off");
        require("블루투스 핸즈프리가 연결되었습니다.".equals(BluetoothNoticeMessage.text(BluetoothNoticeMessage.Kind.HANDS_FREE,true)),"hfp on");
        require("블루투스 핸즈프리 연결이 해제되었습니다.".equals(BluetoothNoticeMessage.text(BluetoothNoticeMessage.Kind.HANDS_FREE,false)),"hfp off");
        require("핸즈프리와 블루투스 오디오가 연결되었습니다.".equals(BluetoothNoticeMessage.text(BluetoothNoticeMessage.Kind.COMBINED,true)),"combined on");
        require("핸즈프리와 블루투스 오디오 연결이 해제되었습니다.".equals(BluetoothNoticeMessage.text(BluetoothNoticeMessage.Kind.COMBINED,false)),"combined off");
        require("블루투스 기기가 연결되었습니다.".equals(BluetoothNoticeMessage.text(BluetoothNoticeMessage.kind("unknown"),true)),"fallback on");
        require("블루투스 기기 연결이 해제되었습니다.".equals(BluetoothNoticeMessage.text(null,false)),"fallback off");
        Context context=new Context();Handler handler=new Handler();Window window=new Window();Callback callback=new Callback();
        BluetoothConnectionNotice notice=new BluetoothConnectionNotice(context,handler,window);
        BluetoothConnectionNotice.Layout closed=new BluetoothConnectionNotice.Layout(0,635,true,false);
        require(!notice.show(false,closed,BluetoothNoticeMessage.Kind.AUDIO,false,callback),"no window without priority evidence");
        require(!notice.show(true,new BluetoothConnectionNotice.Layout(22,635,true,false),BluetoothNoticeMessage.Kind.AUDIO,false,callback),"reject unknown geometry");
        require(notice.show(true,closed,BluetoothNoticeMessage.Kind.AUDIO,false,callback),"show closed panel");
        LinearLayout card=window.card();FrameLayout.LayoutParams params=(FrameLayout.LayoutParams)card.getLayoutParams();
        require(window.x==1304 && window.y==26 && params.width==592 && params.height==BluetoothConnectionNotice.BANNER_HEIGHT,"closed rounded banner geometry");
        require(((GradientDrawable)card.getBackground()).color==0xff34445a,"dark air-notice color");
        require("블루투스 오디오 연결이 해제되었습니다.".contentEquals(((TextView)((android.view.ViewGroup)card.getChildAt(1)).getChildAt(0)).getText()),"fixed message, no identity");
        card.setVisibleWidthForTest(80);rendered(window,handler);require(callback.visible==0,"sliver never acknowledges");
        card.setVisibleWidthForTest(card.getWidth());card.setTranslationX(2);rendered(window,handler);require(callback.visible==0,"moving never acknowledges");
        card.setTranslationX(0);rendered(window,handler);require(callback.visible==1,"fully drawn acknowledges once");
        rendered(window,handler);require(callback.visible==1,"one acknowledgement only");
        notice.validate(false,closed);require(window.current==null && window.removes==1,"priority removes window");
        handler.runDelayed(0);require(callback.unavailable==0,"stale timeout ignored");
        BluetoothConnectionNotice.Layout openWithRail=new BluetoothConnectionNotice.Layout(76,720,false,true);
        require(notice.show(true,openWithRail,BluetoothNoticeMessage.Kind.HANDS_FREE,true,callback),"show open panel with rail");
        card=window.card();params=(FrameLayout.LayoutParams)card.getLayoutParams();
        require(window.x==1292 && window.y==10 && params.width==540 && params.height==BluetoothConnectionNotice.BANNER_HEIGHT,"rail banner geometry");
        require(((GradientDrawable)card.getBackground()).color==0xff45545f,"light air-notice color (ccNC slate since 2026-12-17)");
        notice.validate(true,closed);require(window.current!=null,"geometry change (split folds on voice start) keeps the card");notice.clear();
        require(AirCirculationEvent.parse("SMART_VENT")==AirCirculationEvent.SMART_VENT,"known air event");
        require(AirCirculationEvent.parse("UNKNOWN")==null && AirCirculationEvent.parse(null)==null,"unknown air event rejected");
        require(!notice.showAir(true,closed,null,callback),"unknown air event never displays");
        require(notice.showAir(true,closed,AirCirculationEvent.TUNNEL,callback),"air notice can show with split closed");
        card=window.card();params=(FrameLayout.LayoutParams)card.getLayoutParams();
        require(params.width==592 && params.height==BluetoothConnectionNotice.BANNER_HEIGHT,"air notice shares banner geometry");
        require("터널에 진입하여 외부 공기를 차단합니다.".contentEquals(((TextView)((android.view.ViewGroup)card.getChildAt(1)).getChildAt(0)).getText()),"stock tunnel text");
        card.setVisibleWidthForTest(card.getWidth());card.setTranslationX(0);int before=callback.visible;
        rendered(window,handler);require(callback.visible==before+1,"air notice acknowledges after full draw");
        notice.validate(false,closed);require(window.current==null,"air notice respects priority");
        require(notice.showAir(true,openWithRail,AirCirculationEvent.SMART_VENT,callback),"smart ventilation supports open panel with rail");
        card=window.card();params=(FrameLayout.LayoutParams)card.getLayoutParams();
        require(params.width==540 && params.height==BluetoothConnectionNotice.BANNER_HEIGHT,"air notice respects rail width");
        require("지능형 공기 순환이 시작됩니다.".contentEquals(((TextView)((android.view.ViewGroup)card.getChildAt(1)).getChildAt(0)).getText()),"confirmed OEM smart ventilation text");
        notice.clear();
        Handler second=new Handler();Window failed=new Window();Callback failure=new Callback();
        BluetoothConnectionNotice waiting=new BluetoothConnectionNotice(context,second,failed);
        require(waiting.show(true,closed,BluetoothNoticeMessage.Kind.DEVICE,true,failure),"waiting show");
        failed.current.setAttachedForTest(false);waiting.validate(true,closed);
        require(failed.current!=null,"normal asynchronous window attachment is not cancelled");
        second.runDelayed(0);require(failure.unavailable==1 && failed.current==null,"unrendered window times out");
        failed.fail=true;require(!waiting.show(true,closed,BluetoothNoticeMessage.Kind.DEVICE,true,failure),"attach failure leaves stock");
        System.out.println("BluetoothConnectionNoticeTest passed");
    }
}
