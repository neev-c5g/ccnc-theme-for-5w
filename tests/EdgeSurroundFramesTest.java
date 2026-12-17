package dev.neev.edge;

import java.io.*;

public final class EdgeSurroundFramesTest {
 private static byte[] packet(int kind,long sequence,long time,int width,int height,int length,boolean body)throws Exception{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
  out.writeInt(EdgeHandleSurroundFrames.MAGIC);out.writeInt(kind);out.writeLong(sequence);out.writeLong(time);
  out.writeInt(width);out.writeInt(height);out.writeInt(length);
  if(body){for(int i=0;i<length/4;i++)out.writeInt(0xff123456);}return bytes.toByteArray();
 }
 private static DataInputStream input(byte[] bytes){return new DataInputStream(new ByteArrayInputStream(bytes));}
 private static EdgeHandleSurroundFrames.Clock clock(final long now){return new EdgeHandleSurroundFrames.Clock(){public long now(){return now;}};}
 private static void rejected(EdgeHandleSurroundFrames r,byte[] bytes,long now)throws Exception{
  try{r.read(input(bytes),clock(now));throw new AssertionError("accepted invalid frame");}catch(IOException expected){}
 }
 public static void main(String[] args)throws Exception{
  EdgeHandleSurroundFrames r=new EdgeHandleSurroundFrames();
  byte[] valid=packet(1,1,1000,320,360,EdgeHandleSurroundFrames.BYTES,true);
  EdgeHandleSurroundFrames.Frame frame=r.read(input(valid),clock(1001));
  if(frame.pixels.length!=115200 || frame.pixels[0]!=0xff123456)throw new AssertionError();
  if(!EdgeHandleSurroundFrames.fresh(frame,1500)||EdgeHandleSurroundFrames.fresh(frame,1501))throw new AssertionError("display freshness");
  rejected(r,valid,1001);
  rejected(r,packet(1,2,1000,320,360,EdgeHandleSurroundFrames.BYTES,true),1501);
  rejected(r,packet(1,2,2001,320,360,EdgeHandleSurroundFrames.BYTES,true),2000);
  rejected(r,packet(1,2,2000,1,360,EdgeHandleSurroundFrames.BYTES,false),2000);
  rejected(r,packet(1,2,2000,320,360,EdgeHandleSurroundFrames.BYTES,false),2000);
  frame=r.read(input(packet(0,2,2000,0,0,0,false)),clock(2000));
  if(frame.kind!=0 || frame.pixels!=null)throw new AssertionError();
  // A stream may block before its next header arrives. The freshness clock
  // must be sampled after that wait, not when the read was requested.
  final long[] delayedNow={0};
  InputStream delayed=new FilterInputStream(new ByteArrayInputStream(packet(0,3,3000,0,0,0,false))){
   @Override public int read()throws IOException{delayedNow[0]=3000;return super.read();}
   @Override public int read(byte[] b,int off,int len)throws IOException{delayedNow[0]=3000;return super.read(b,off,len);}
  };
  frame=r.read(new DataInputStream(delayed),new EdgeHandleSurroundFrames.Clock(){public long now(){return delayedNow[0];}});
  if(frame.sequence!=3)throw new AssertionError("clock sampled before packet arrived");
  System.out.println("surround frame stream checks passed");
 }
}
