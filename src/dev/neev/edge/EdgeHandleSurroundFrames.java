package dev.neev.edge;

import java.io.DataInputStream;
import java.io.IOException;

/** Decoder for a local camera-frame stream. It does not access camera memory. */
final class EdgeHandleSurroundFrames {
 static final int MAGIC=0x43535631, WIDTH=320, HEIGHT=360, BYTES=WIDTH*HEIGHT*4;
 static final int CLEAR=0, VIDEO=1;
 static final long MAX_AGE_MS=500;
 interface Clock {long now();}
 static final class Frame {
  final long sequence,time; final int kind; final int[] pixels;
  Frame(long sequence,long time,int kind,int[] pixels){this.sequence=sequence;this.time=time;this.kind=kind;this.pixels=pixels;}
 }
 static boolean freshTime(long stamp,long now){return stamp>=0 && now>=stamp && now-stamp<=MAX_AGE_MS;}
 static boolean fresh(Frame frame,long now){return frame!=null && freshTime(frame.time,now);}
 private long lastSequence=-1;
 Frame read(DataInputStream in,Clock clock) throws IOException {
  if(in.readInt()!=MAGIC)throw new IOException("invalid frame marker");
  int kind=in.readInt();long sequence=in.readLong(),time=in.readLong();
  int width=in.readInt(),height=in.readInt(),length=in.readInt();
  long now=clock.now();
  if(sequence<0 || sequence<=lastSequence || time<0 || now<time || now-time>MAX_AGE_MS)
   throw new IOException("stale or out-of-order frame");
  if(kind==CLEAR) {
   if(width!=0 || height!=0 || length!=0)throw new IOException("invalid clear");
   lastSequence=sequence;return new Frame(sequence,time,kind,null);
  }
  if(kind!=VIDEO || width!=WIDTH || height!=HEIGHT || length!=BYTES)throw new IOException("unsupported frame");
  byte[] bytes=new byte[BYTES];in.readFully(bytes);int[] pixels=new int[WIDTH*HEIGHT];
  for(int i=0,j=0;i<pixels.length;i++,j+=4)
   pixels[i]=((bytes[j]&255)<<24)|((bytes[j+1]&255)<<16)|((bytes[j+2]&255)<<8)|(bytes[j+3]&255);
  lastSequence=sequence;return new Frame(sequence,time,kind,pixels);
 }
}
