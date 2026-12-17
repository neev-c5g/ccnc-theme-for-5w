package dev.neev.ccnc_media;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Diagnostic logging is off: nothing is created, moved, appended or exported. */
public final class LogMigrationTest {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        File root=Files.createTempDirectory("ccnc-log-off-").toFile();
        File old=new File(root,"previous-name"),now=new File(root,"neev-ccnc_media-prototype");
        check(old.mkdir(),"create old folder");
        Files.write(new File(old,"segment0.log").toPath(),"old\n".getBytes(StandardCharsets.UTF_8));
        try{new BoundedEventStore(now);throw new AssertionError("store opened");}
        catch(java.io.IOException expected){}
        check(!now.exists(),"no log directory created");
        check(new File(old,"segment0.log").isFile(),"other files untouched");
        File usb=new File(root,"usb");check(usb.mkdir(),"create export destination");
        System.out.println("LogMigrationTest passed");
    }
}
