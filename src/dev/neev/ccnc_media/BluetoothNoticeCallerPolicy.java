package dev.neev.ccnc_media;
/** A capability-bound one-way callback can have an unavailable PID. */
final class BluetoothNoticeCallerPolicy {
 static boolean accept(int actualUid,int actualPid,int expectedUid,boolean verifiedPid){
  return expectedUid>=0 && actualUid==expectedUid && actualPid>=0 && (actualPid==0 || verifiedPid);
 }
 private BluetoothNoticeCallerPolicy(){}
}
