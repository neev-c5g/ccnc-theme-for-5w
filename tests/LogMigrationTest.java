package dev.neev.ccnc_media;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public final class LogMigrationTest {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static void write(File f,String value)throws Exception{Files.write(f.toPath(),value.getBytes(StandardCharsets.UTF_8));}
    private static String read(File f)throws Exception{return new String(Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8);}
    public static void main(String[] args)throws Exception{
        File root=Files.createTempDirectory("ccnc-log-migration-").toFile();
        File old=new File(root,"ev6-ccnc_media-prototype"),now=new File(root,"neev-ccnc_media-prototype");
        check(old.mkdir(),"create legacy");write(new File(old,"segment0.log"),"old-data\n");
        BoundedEventStore store=new BoundedEventStore(now);
        check(!old.exists(),"legacy folder moved");
        check(read(new File(now,"segment0.log")).equals("old-data\n"),"old log retained");
        store.append(BoundedEventStore.Event.NAV_READY,"line\nbreak");
        check(read(new File(now,"segment0.log")).contains("NAV_READY line break"),"append sanitizes newline");
        store.close();

        // If both generations already exist, retain the old data separately.
        check(old.mkdir(),"recreate legacy");write(new File(old,"segment1.log"),"older-data\n");
        store=new BoundedEventStore(now);
        check(!old.exists(),"old folder archived");
        check(read(new File(now,"previous-1/segment1.log")).equals("older-data\n"),"archive retained");
        File usb=new File(root,"usb");check(usb.mkdir(),"create export destination");
        File existing=new File(usb,"existing.txt");write(existing,"keep");
        for(int i=0;i<6;i++){store.export(usb,"NAV");store.export(usb,"PANEL");}
        check(usb.list().length==1 && read(existing).equals("keep"),"USB export disabled and existing files untouched");
        check(read(new File(now,"previous-1/segment1.log")).equals("older-data\n"),"internal archive remains");
        check(read(new File(now,"segment0.log")).startsWith("old-data"),"internal log remains");
        store.close();

        // Unexpected legacy files are not removed or treated as directories.
        File separate=new File(root,"other");check(separate.mkdir(),"create separate");
        File invalid=new File(separate,"ev6-ccnc_media-prototype");write(invalid,"keep");
        try{new BoundedEventStore(new File(separate,"neev-ccnc_media-prototype"));throw new AssertionError("invalid old path accepted");}
        catch(java.io.IOException expected){check(read(invalid).equals("keep"),"invalid old path preserved");}
        System.out.println("LogMigrationTest passed");
    }
}
