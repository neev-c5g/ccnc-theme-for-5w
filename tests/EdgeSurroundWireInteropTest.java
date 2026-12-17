package dev.neev.edge;
import java.io.DataInputStream;
public final class EdgeSurroundWireInteropTest {
 public static void main(String[] args)throws Exception {
  EdgeHandleSurroundFrames reader=new EdgeHandleSurroundFrames();
  EdgeHandleSurroundFrames.Frame f=reader.read(new DataInputStream(System.in),new EdgeHandleSurroundFrames.Clock(){public long now(){return 1000;}});
  if(f.kind!=1 || f.sequence!=7 || f.pixels.length!=115200 || f.pixels[0]!=0xff123456 || f.pixels[115199]!=0xff123456)throw new AssertionError();
  System.out.println("native sender and widget decoder agree");
 }
}
