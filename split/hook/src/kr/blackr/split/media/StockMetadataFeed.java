package kr.blackr.split.media;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.SystemClock;
import splitmedia.MediaSnapshot;
import splitmedia.StockMediaAdapter;

/** Display-only stock media updates for the selected source, owned by the UI thread. */
final class StockMetadataFeed extends BroadcastReceiver {
    private final Context context;
    private final BluetoothMediaController.Listener listener;
    private final StockMediaAdapter adapter = new StockMediaAdapter();
    private int mode = -1;
    private long observed;
    private boolean registered;
    private final StreamingStatusFeed streaming=new StreamingStatusFeed();

    private final StationArtworkFeed station;
    StockMetadataFeed(Context context,final BluetoothMediaController.Listener listener,android.os.Handler ui,android.os.Handler worker) {
        station=new StationArtworkFeed(context,ui,worker,new StationArtworkFeed.Sink(){
            public void show(int source,String title,String artist,int play,byte[] image){
                if(source!=mode || SystemClock.elapsedRealtime()-observed>2500)return;
                if(image==null)listener.onMedia(adapter.streaming(source,title,artist,play,-1,-1));
                else listener.onArtwork(title,image);
            }
        });
        this.context = context;
        this.listener = listener;
        streaming.install(context.getClassLoader(), new android.os.Handler(android.os.Looper.getMainLooper()),
                new StreamingStatusFeed.Sink() {
            public void update(String t,String a,int playing,long pos,long duration,byte[] art) {
                if (SystemClock.elapsedRealtime()-observed>2500) return;
                MediaSnapshot snapshot=adapter.streaming(mode,t,a,playing,pos,duration);
                listener.onMedia(snapshot);
                if(art!=null)listener.onArtwork(snapshot.title,art);
            }
        });
    }

    void select(int next, long timestamp) {
        observed = timestamp;
        if (mode == next) return;
        if (registered) {
            context.unregisterReceiver(this);
            registered = false;
        }
        mode = next;
        streaming.select(mode);station.select(mode);
        adapter.reset(mode);
        listener.onUnavailable();
        String action, pkg;
        switch (mode) {
            case 2: case 3: case 4:
                action="com.hkmc.radio.widgetupdate"; pkg="com.hkmc.av.app.radioge"; break;
            case 49:
                action="com.hkmc.audio.usb.widgetupdate"; pkg="com.daudio.av.app.usbmusic"; break;
            case 115:
                action="com.hkmc.dipoaudio.widgetupdate"; pkg="com.daudio.app.dipo"; break;
            case 116:
                action="com.hkmc.gpmaudio.widgetupdate"; pkg="com.google.android.projection.sink"; break;
            case 129:
                action="com.hkmc.nature_sound.widgetupdate"; pkg="com.hkmc.av.app.naturesound"; break;
            case 131: case 132:
                action=mode==131?"com.hkmc.genie_music.widgetupdate":"com.hkmc.melon_music.widgetupdate";
                pkg="com.daudio.app.musicstreaming"; break;
            default: return;
        }
        try {
            context.registerReceiver(this, new IntentFilter(action));
            registered = true;
            context.sendBroadcast(new Intent("com.hkmc.request.widgetupdate").setPackage(pkg));
        } catch (RuntimeException e) {
            android.util.Log.w("CustomSplitMedia", "Stock update unavailable for mode " + mode, e);
        }
    }

    @Override public void onReceive(Context ignored, Intent intent) {
        if (!registered || SystemClock.elapsedRealtime()-observed > 2500) return;
        MediaSnapshot value = adapter.readDisplayUpdate(mode, intent);
        if (value != null) {
            listener.onMedia(value);
            if(mode==2||mode==3||mode==4)station.requestStationLogo(mode,value.title,value.artist);
            try {
                if(mode==129)station.requestNature(value.title,intent.getStringExtra("artwork_uri"));
                byte[] bytes=intent.getByteArrayExtra("artwork_raw_image");
                if(bytes!=null && bytes.length<=524288) listener.onArtwork(value.title,bytes);
            } catch(RuntimeException ignoredMalformedArt) {}
        }
    }
}
