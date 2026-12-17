package dev.neev.ccnc_media;
import java.security.SecureRandom;
public final class BluetoothNoticeEnvelopeTest {
 static void ok(boolean v){if(!v)throw new AssertionError();}
 public static void main(String[] args){
  SecureRandom rng=new SecureRandom(); BluetoothConnectionEvents.Event event=BluetoothConnectionEvents.Event.A2DP_CONNECTED;
  BluetoothNoticeEnvelope request=BluetoothNoticeEnvelope.create(event,100,600,rng);
  ok(request!=null);byte[] token=request.nonceForDelivery();
  ok(token.length==16);
  ok(!request.consumeReply(token,601) && !request.consumeReply(token,99));
  byte[] forged=token.clone();forged[0]^=1;ok(!request.consumeReply(forged,101));
  ok(!request.consumeReply(new byte[15],101) && !request.consumeReply(null,101));
  byte[] modified=token.clone();modified[1]^=1;ok(!request.consumeReply(modified,101));
  ok(request.consumeReply(token,101) && !request.consumeReply(token,101));
  ok(BluetoothNoticeEnvelope.create(event,100,1601,rng)==null);
  ok(BluetoothNoticeEnvelope.create(event,100,99,rng)==null);
  ok(BluetoothNoticeEnvelope.create(null,100,600,rng)==null);
  request.clear();ok(!request.consumeReply(forged,101) && !request.consumeReply(new byte[16],101) && request.nonceForDelivery()==null);
  System.out.println("Bluetooth notice envelope passed");
 }
}
