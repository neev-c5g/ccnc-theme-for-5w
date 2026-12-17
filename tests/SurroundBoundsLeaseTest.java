package dev.neev.ccnc_media;
public final class SurroundBoundsLeaseTest {
 private static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  SurroundBoundsLease lease=new SurroundBoundsLease();
  SurroundGeometry box=SurroundGeometry.create(1920,720,1280,0,1920,720);
  check(!lease.update(2000,3000,box));check(lease.get(2000)==null);
  check(!lease.update(5001,4000,box));check(lease.get(5001)==null);
  check(lease.update(5000,4000,box));check(lease.remaining(5000)==3000);check(lease.get(7999)==box);check(lease.get(8000)==null);
  check(lease.update(9000,9000,box));lease.clear();check(lease.get(9001)==null);
  check(!lease.update(10000,10000,null));
  System.out.println("surround panel bounds lease checks passed");
 }
}
