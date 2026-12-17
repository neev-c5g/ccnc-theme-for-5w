package kr.blackr.split.stock;

import android.app.Service;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.widget.RemoteViews;
import kr.blackr.split.sdk.WidgetPalette;
import kr.blackr.split.sdk.WidgetProtocol;
import kr.blackr.split.sdk.WidgetStyle;

/**
 * Shared plumbing for the built-in pages that show stock information in the custom split
 * (voice answers, weather, compass, ...): one subscriber, frames on demand or on a timer.
 * Main thread only.
 */
public abstract class BuiltinWidgetService extends Service {
    protected final Handler ui=new Handler();
    private Messenger client;private String token;
    protected WidgetPalette palette=WidgetPalette.automatic(0xff20242b);
    protected WidgetStyle style=WidgetStyle.of(WidgetProtocol.STYLE_PLEOS);
    protected boolean light;
    private final Messenger incoming=new Messenger(new Handler(){@Override public void handleMessage(Message message){
        Bundle data=message.getData();String next=data==null?null:data.getString(WidgetProtocol.KEY_INSTANCE);
        if(message.what==WidgetProtocol.SUBSCRIBE && message.replyTo!=null && next!=null && data.getInt(WidgetProtocol.KEY_VERSION,-1)==WidgetProtocol.VERSION){
            boolean first=client==null;
            client=message.replyTo;token=next;
            light=WidgetProtocol.THEME_LIGHT.equals(data.getString(WidgetProtocol.KEY_THEME));
            palette=WidgetPalette.fromSubscription(data);style=WidgetStyle.fromSubscription(data);
            if(first)onStartFeed();
            refresh();
        }else if(message.what==WidgetProtocol.UNSUBSCRIBE && next!=null && next.equals(token))stop();
    }});
    private final Runnable send=new Runnable(){public void run(){
        if(client==null)return;
        RemoteViews view;
        try{view=render();}catch(RuntimeException failure){android.util.Log.w("CustomSplitStock",getClass().getSimpleName()+" render failed",failure);view=null;}
        if(view==null)return;
        Message frame=Message.obtain(null,WidgetProtocol.FRAME);Bundle data=new Bundle();
        data.putInt(WidgetProtocol.KEY_VERSION,WidgetProtocol.VERSION);data.putString(WidgetProtocol.KEY_INSTANCE,token);
        data.putParcelable(WidgetProtocol.KEY_REMOTE_VIEWS,view);frame.setData(data);
        try{client.send(frame);}catch(RemoteException e){stop();return;}
        long every=refreshEveryMs();
        if(every>0){ui.removeCallbacks(this);ui.postDelayed(this,every);}
    }};
    /** Build the page; null keeps the previous frame. */
    protected abstract RemoteViews render();
    /** Periodic redraw interval, or 0 to draw only on refresh(). */
    protected long refreshEveryMs(){return 0;}
    /** Start listening to the stock source (first subscriber). */
    protected void onStartFeed(){}
    /** Stop listening (no subscriber). */
    protected void onStopFeed(){}
    protected final boolean subscribed(){return client!=null;}
    /** Any thread. */
    protected final void refresh(){ui.removeCallbacks(send);ui.post(send);}
    protected final int id(String name,String type){return getResources().getIdentifier(name,type,getPackageName());}
    protected final int muted(){return (palette.foreground&0x00ffffff)|0xa8000000;}
    private void stop(){boolean had=client!=null;ui.removeCallbacks(send);client=null;token=null;if(had)onStopFeed();}
    @Override public IBinder onBind(Intent i){return incoming.getBinder();}
    @Override public boolean onUnbind(Intent i){stop();return false;}
    @Override public void onDestroy(){stop();super.onDestroy();}
}
