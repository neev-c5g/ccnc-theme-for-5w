package dev.neev.edge;
public final class EdgeSurroundGateTest {
 private static void test(boolean expected,boolean actual){if(expected!=actual)throw new AssertionError();}
 public static void main(String[] args){
  test(true,EdgeHandleSurroundGate.selected(true,22,true,640,600,640,600));
  test(true,EdgeHandleSurroundGate.selected(true,22,true,640,600,576,540));
  test(false,EdgeHandleSurroundGate.selected(false,22,true,640,600,640,600));
  test(false,EdgeHandleSurroundGate.selected(true,21,true,640,600,640,600));
  test(false,EdgeHandleSurroundGate.selected(true,22,false,640,600,640,600));
  test(false,EdgeHandleSurroundGate.selected(true,22,true,640,600,575,600));
  test(false,EdgeHandleSurroundGate.selected(true,22,true,640,600,640,539));
  test(false,EdgeHandleSurroundGate.selected(true,22,true,0,600,0,600));
  test(false,EdgeHandleSurroundGate.selected(true,22,true,640,600,641,600));
  System.out.println("surround widget selection checks passed");
 }
}
