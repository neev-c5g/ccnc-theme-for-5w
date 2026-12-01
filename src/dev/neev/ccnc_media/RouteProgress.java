package dev.neev.ccnc_media;

import android.os.SystemClock;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Read final-point updates emitted by this navigation process. No route labels are retained. */
final class RouteProgress {
    private static final Pattern RECORD=Pattern.compile("\\btyp:0\\b(?:(?!\\btyp:).)*");
    private static final Pattern DESTINATION=Pattern.compile("\\bico:103\\b");
    private static final Pattern METERS=Pattern.compile("\\brd:(\\d+)\\b");
    private static final Pattern MINUTES=Pattern.compile("\\brt:(\\d+)\\b");
    private static final Pattern BATTERY=Pattern.compile("\\bsoc:(\\d+)\\b");

    private static int field(Pattern pattern,String record,int max){
        Matcher field=pattern.matcher(record);
        if(!field.find())return -1;
        try{
            int value=Integer.parseInt(field.group(1));
            return value<=max?value:-1;
        }catch(NumberFormatException invalid){return -1;}
    }
    static final class Point {
        final int meters,minutes,soc;
        final long at;
        Point(int meters,int minutes,int soc,long at){
            this.meters=meters;this.minutes=minutes;this.soc=soc;this.at=at;
        }
    }
    private volatile Point latest;
    private volatile boolean stopped;
    private Process process;
    private final int pid=android.os.Process.myPid();
    void start(){new Thread(this::observe,"ccnc-route-progress").start();}
    synchronized void stop(){stopped=true;latest=null;if(process!=null)process.destroy();}
    static boolean fresh(long received,long now){
        return received>0 && now>=received && now-received<4000;
    }
    Point current(long now){
        Point value=latest;
        return value!=null && fresh(value.at,now)?value:null;
    }
    static Point parse(String line,long at){
        int items=line.indexOf("[NEngRG][P][TBT][Items]");
        if(items<0)return null;
        Matcher records=RECORD.matcher(line).region(items,line.length());
        while(records.find()){
            String record=records.group();
            if(DESTINATION.matcher(record).find())
                return new Point(field(METERS,record,Integer.MAX_VALUE),field(MINUTES,record,10080),
                        field(BATTERY,record,100),at);
        }
        return null;
    }
    private void observe(){
        SimpleDateFormat clock=new SimpleDateFormat("yyyy MM-dd HH:mm:ss.SSS",Locale.US);
        SimpleDateFormat year=new SimpleDateFormat("yyyy ",Locale.US);
        Pattern own=Pattern.compile("^.{18} I/Navi\\s*\\(\\s*"+pid+"\\):");
        long since=System.currentTimeMillis();
        try{
            synchronized(this){
                if(stopped)return;
                process=new ProcessBuilder("/system/bin/logcat","-b","main","-v","time","Navi:I","*:S").start();
            }
            try(BufferedReader input=new BufferedReader(new InputStreamReader(process.getInputStream()))){
                String line;
                while(!stopped&&(line=input.readLine())!=null){
                    if(line.indexOf("[TBT][Items]")<0||!own.matcher(line).find())continue;
                    long wall=System.currentTimeMillis();
                    long sent=clock.parse(year.format(new Date(wall))+line.substring(0,18)).getTime();
                    if(sent<since||sent>wall+1000||wall-sent>=4000)continue;
                    Point p=parse(line,SystemClock.elapsedRealtime()-Math.max(0,wall-sent));
                    if(p!=null)latest=p;
                }
            }
        }catch(Exception unavailable){
            // Fresh broadcast data remains available if the navigation build does not emit these events.
        }finally{synchronized(this){if(process!=null)process.destroy();process=null;}}
    }
}
