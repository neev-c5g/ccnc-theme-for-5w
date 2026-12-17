package dev.neev.ccnc_media;
public final class BluetoothNoticeTrackerTest {
 static void ok(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception {
  int[] ids=new int[BluetoothConnectionEvents.Event.values().length];for(int i=0;i<ids.length;i++)ids[i]=100+i;
  BluetoothNoticeTracker t=new BluetoothNoticeTracker(new BluetoothConnectionEvents(ids));
  ok(t.current()==null);t.enter(100);ok(t.current()==BluetoothConnectionEvents.Event.A2DP_CONNECTED);
  final boolean[] other={false};Thread worker=new Thread(()->{other[0]=t.current()==null;});worker.start();worker.join();ok(other[0]);
  t.enter(999);ok(t.current()==null);t.exit();ok(t.current()==BluetoothConnectionEvents.Event.A2DP_CONNECTED);
  t.enter(101);ok(t.current()==BluetoothConnectionEvents.Event.A2DP_DISCONNECTED);t.exit();t.exit();ok(t.current()==null);t.exit();
  System.out.println("Bluetooth notice tracker passed");
 }
}
