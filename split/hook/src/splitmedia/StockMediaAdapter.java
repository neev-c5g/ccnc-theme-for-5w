package splitmedia;

import android.content.Intent;
import android.os.Bundle;
import java.util.Locale;

/** Read-only adapter. Callers must verify origin and use a reliable current source mode. */
public final class StockMediaAdapter {
    private boolean stockPlaybackKnown;
    private String streamingTitle;
    private final MediaState state = new MediaState();
    public MediaSnapshot reset(int currentMode) {
        stockPlaybackKnown=false;
        streamingTitle=null;
        return state.reset(currentMode);
    }
    /** Call from the stock status callback only after its origin has been checked. */
    public MediaSnapshot acceptBluetooth(int currentMode, boolean originVerified,
            String title, String artist, int stockPlayState, long position, long duration) {
        if (!originVerified || currentMode != 54) return null;
        // Stock UI treats 1 as play; other values and time units need vehicle validation.
        MediaSnapshot.Playback playback=stockPlayState==1
                ? MediaSnapshot.Playback.PLAYING : stockPlayState==0 ? MediaSnapshot.Playback.PAUSED : MediaSnapshot.Playback.UNKNOWN;
        return state.update(currentMode,true,title,true,artist,true,playback,true,position,true,duration);
    }
    public MediaSnapshot accept(int currentMode, Intent intent, boolean originVerified) {
        return originVerified ? readDisplayUpdate(currentMode, intent) : null;
    }
    /** Broadcast metadata is display-only. It never authorizes a command or changes the source. */
    public MediaSnapshot readDisplayUpdate(int currentMode, Intent intent) {
        if (intent == null || !matches(currentMode,intent.getAction())) return null;
        try {
            Bundle b=intent.getExtras(); if(b==null)return null;
            boolean radio=currentMode==2||currentMode==3||currentMode==4;
            String titleKey=currentMode==129?"title":"filename";
            boolean hasTitle=radio ? b.containsKey("frq_total") : b.containsKey(titleKey);
            String title=radio ? radioTitle(b,currentMode) : string(b,titleKey);
            if(radio && hasTitle && title==null) return null;
            boolean hasArtist=b.containsKey(radio?"broad_name":"artist_name");
            String artist=string(b,radio?"broad_name":"artist_name");
            boolean hasPlayback=!radio && b.containsKey("playstate");
            MediaSnapshot.Playback playing=MediaSnapshot.Playback.UNKNOWN;
            if(hasPlayback){Object raw=b.get("playstate");int v=raw instanceof Integer?(Integer)raw:-1;
                // DiPO includes -1 on time/artwork-only updates; it is not a new state.
                if(currentMode==115 && v==-1)hasPlayback=false;
                if(v==1)playing=MediaSnapshot.Playback.PLAYING;
                else if(v==0 || (currentMode==115&&v==2))playing=MediaSnapshot.Playback.PAUSED;
            }
            if(currentMode==131 || currentMode==132) {
                if(hasTitle)track(title);
                if(hasPlayback)stockPlaybackKnown=playing!=MediaSnapshot.Playback.UNKNOWN;
            }
            boolean pos=!radio&&b.containsKey("audio_current_time"), dur=!radio&&b.containsKey("audio_total_time");
            return state.update(currentMode,hasTitle,title,hasArtist,artist,hasPlayback,playing,
                    pos,number(b,"audio_current_time"),dur,number(b,"audio_total_time"));
        } catch(RuntimeException ignored){return null;}
    }
    public MediaSnapshot streaming(int mode,String title,String artist,int playing,long position,long duration) {
        if((mode==131 || mode==132) && title!=null && !title.isEmpty())track(title);
        return state.update(mode,title!=null&&!title.isEmpty(),title,artist!=null&&!artist.isEmpty(),artist,
                !stockPlaybackKnown && (playing==0||playing==1),playing==1?MediaSnapshot.Playback.PLAYING:MediaSnapshot.Playback.PAUSED,
                position>=0,position,duration>0,duration);
    }
    private void track(String title){
        if(streamingTitle==null ? title!=null : !streamingTitle.equals(title)){
            streamingTitle=title;
            stockPlaybackKnown=false;
        }
    }
    private static String string(Bundle b,String key){Object x=b.get(key);return x instanceof String?(String)x:null;}
    private static long number(Bundle b,String key){Object x=b.get(key);return x instanceof Number?((Number)x).longValue():-1;}
    private static String radioTitle(Bundle b,int mode){Object x=b.get("frq_total");if(!(x instanceof Float))return null;float f=(Float)x;if(Float.isNaN(f)||Float.isInfinite(f)||f<=0)return null;String band=string(b,"radio_mode");return (band==null?(mode==4?"AM":"FM"):band)+" "+String.format(Locale.US,"%.1f",f);}
    private static boolean matches(int mode,String action){
        return (mode==2||mode==3||mode==4)&&"com.hkmc.radio.widgetupdate".equals(action)
            ||mode==49&&"com.hkmc.audio.usb.widgetupdate".equals(action)
            ||mode==115&&"com.hkmc.dipoaudio.widgetupdate".equals(action)
            ||mode==116&&"com.hkmc.gpmaudio.widgetupdate".equals(action)
            ||mode==129&&"com.hkmc.nature_sound.widgetupdate".equals(action)
            ||mode==131&&"com.hkmc.genie_music.widgetupdate".equals(action)
            ||mode==132&&"com.hkmc.melon_music.widgetupdate".equals(action);
    }
}
