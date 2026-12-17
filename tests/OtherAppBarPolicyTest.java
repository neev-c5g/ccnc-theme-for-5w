package dev.neev.ccnc_media;

public final class OtherAppBarPolicyTest {
 public static void main(String[] args) {
  if (!OtherAppBarPolicy.allowed(true,true,true,OtherAppBarPolicy.Foreground.SUPPORTED,true)) throw new AssertionError();
  if (OtherAppBarPolicy.allowed(false,true,true,OtherAppBarPolicy.Foreground.SUPPORTED,true)
      || OtherAppBarPolicy.allowed(true,false,true,OtherAppBarPolicy.Foreground.SUPPORTED,true)
      || OtherAppBarPolicy.allowed(true,true,false,OtherAppBarPolicy.Foreground.SUPPORTED,true)
      || OtherAppBarPolicy.allowed(true,true,true,OtherAppBarPolicy.Foreground.PRIORITY,true)
      || OtherAppBarPolicy.allowed(true,true,true,OtherAppBarPolicy.Foreground.UNKNOWN,true)
      || OtherAppBarPolicy.allowed(true,true,true,OtherAppBarPolicy.Foreground.SUPPORTED,false)) throw new AssertionError();
  System.out.println("PASS: other-app bar fails closed");
 }
}
