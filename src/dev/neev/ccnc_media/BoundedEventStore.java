package dev.neev.ccnc_media;

import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;

/** Diagnostic logging is turned off: no log directory or file is created. The class keeps the installed DEX ABI. */
public final class BoundedEventStore implements Closeable {
    private static final int MAX_TEXT_BYTES=1024;
    public static final int SEGMENT_BYTES=32768;
    private static final Charset UTF8=Charset.forName("UTF-8");
    private final File dir;
    private final File[] segments=new File[2];
    private int active;
    private boolean closed;

    // Enum order is part of the installed DEX ABI. Keep existing constants.
    public enum Event {
        NAV_LOADED,NAV_READY,NAV_ATTACH,NAV_PAUSE,NAV_MAP_MISSING,
        VIEW_UNKNOWN,VIEW_CLOSED,VIEW_OPEN,SOCKET_CONNECTED,SOCKET_DISCONNECTED,
        PANEL_LOADED,PANEL_READY,PANEL_UNAVAILABLE,PANEL_ENABLED,PANEL_DISABLED,
        BT_CONTROL_BRIDGE,BT_CONTROL_RESULT,BT_RECEIVED,BT_UID_REJECTED,
        BT_PARSE_REJECTED,BT_CANDIDATE,BT_CLEARED,USB_EXPORT_FAILED,QUEUE_DROPPED,
        OSD_HOOK_READY,OSD_HOOK_UNAVAILABLE,OSD_DECISION,NAV_LOG_PROBE
    }

    /** Always refuses, so the installed logger's worker stops before touching the disk. */
    public BoundedEventStore(File directory) throws IOException {
        throw new IOException("diagnostic logging disabled");
    }

    /** Kept for the installed DEX ABI; nothing is moved any more. */
    private static void migrateLegacy(File destination) throws IOException {}

    /** Never writes. Kept for the installed logger's ABI. */
    public void append(Event event,String text) throws IOException {
        throw new IOException("diagnostic logging disabled");
    }

    private static String clean(String text){
        if(text==null)return "";
        StringBuilder out=new StringBuilder();int offset=0,bytes=0;
        while(offset<text.length()){
            int cp=text.codePointAt(offset);offset+=Character.charCount(cp);
            if(Character.isISOControl(cp)||cp==8232||cp==8233)cp=' ';
            String value=new String(Character.toChars(cp));bytes+=value.getBytes(UTF8).length;
            if(bytes>MAX_TEXT_BYTES)break;out.append(value);
        }
        return out.toString();
    }

    /** Kept for the installed logger's ABI. USB export is deliberately disabled. */
    public void export(File destination,String role) throws IOException {
        // The original DEX invokes this after MEDIA_MOUNTED. Never write there.
    }

    @Override public void close(){closed=true;}
}
