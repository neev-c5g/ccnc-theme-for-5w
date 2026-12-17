package dev.neev.ccnc_media;
public final class BluetoothNoticeCallerPolicyTest {
 static void ok(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  ok(BluetoothNoticeCallerPolicy.accept(1000,0,1000,false));
  ok(BluetoothNoticeCallerPolicy.accept(1000,123,1000,true));
  ok(!BluetoothNoticeCallerPolicy.accept(1000,123,1000,false));
  ok(!BluetoothNoticeCallerPolicy.accept(1001,0,1000,true));
  ok(!BluetoothNoticeCallerPolicy.accept(1000,-1,1000,true));
  ok(!BluetoothNoticeCallerPolicy.accept(1000,0,-1,true));
  System.out.println("Bluetooth notice caller policy passed");
 }
}
