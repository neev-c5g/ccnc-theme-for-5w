package dev.neev.ccnc_media;

import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;

/** Two bounded log segments. Legacy diagnostics are moved, never discarded. */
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

    public BoundedEventStore(File directory) throws IOException {
        if(directory==null)throw new IOException("missing directory");
        migrateLegacy(directory);
        if((!directory.isDirectory()&&!directory.mkdirs())||!directory.isDirectory())
            throw new IOException("log directory unavailable");
        dir=directory;
        segments[0]=new File(dir,"segment0.log");segments[1]=new File(dir,"segment1.log");
        for(File file:segments)if(file.exists()&&(!file.isFile()||file.length()>SEGMENT_BYTES))
            throw new IOException("invalid existing log");
        active=segments[1].lastModified()>segments[0].lastModified()?1:0;
    }

    /** Same-parent atomic rename preserves old diagnostics without overwriting new ones. */
    private static void migrateLegacy(File destination) throws IOException {
        if(!"neev-ccnc_media-prototype".equals(destination.getName()))return;
        File parent=destination.getParentFile();if(parent==null)return;
        File legacy=new File(parent,"ev6-ccnc_media-prototype"); // read-only compatibility alias
        if(!legacy.exists())return;
        if(!legacy.isDirectory())throw new IOException("legacy log is not a directory");
        if(!destination.exists()){
            if(!legacy.renameTo(destination))throw new IOException("legacy log move failed");
            return;
        }
        if(!destination.isDirectory())throw new IOException("log destination is not a directory");
        for(int i=1;i<=1000;i++){
            File archive=new File(destination,"previous-"+i);
            if(archive.exists())continue;
            if(!legacy.renameTo(archive))throw new IOException("legacy log archive failed");
            return;
        }
        throw new IOException("too many previous log directories");
    }

    public void append(Event event,String text) throws IOException {
        if(closed||event==null)throw new IOException("log unavailable");
        String clean=clean(text);
        byte[] bytes=(System.currentTimeMillis()+" "+event.name()+(clean.length()==0?"":" "+clean)+"\n").getBytes(UTF8);
        if(bytes.length>SEGMENT_BYTES)throw new IOException("record too large");
        if(segments[active].length()+bytes.length>SEGMENT_BYTES){
            active=1-active;new FileOutputStream(segments[active],false).close();
        }
        FileOutputStream stream=new FileOutputStream(segments[active],true);
        try{stream.write(bytes);}finally{stream.close();}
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
