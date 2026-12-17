package kr.blackr.split.core;

/** Interprets only states observed on the target head unit. Unknown states stay unknown. */
public final class PhoneState {
 public enum Kind { IDLE, INCOMING, ACTIVE, UNKNOWN }
 public final Kind kind;
 public final String caller;
 public final long elapsedMillis;
 private PhoneState(Kind kind,String caller,long elapsedMillis){this.kind=kind;this.caller=caller;this.elapsedMillis=elapsedMillis;}
 public static PhoneState fromStock(int status,String name,String number,long elapsedMillis){
  Kind kind=status==0?Kind.IDLE:status==4?Kind.INCOMING:status==2?Kind.ACTIVE:Kind.UNKNOWN;
  if(kind==Kind.IDLE||kind==Kind.UNKNOWN)return new PhoneState(kind,"",-1);
  String caller=clean(name);if(caller.isEmpty())caller=clean(number);
  long elapsed=kind==Kind.ACTIVE&&elapsedMillis>=0&&elapsedMillis<=7L*24*60*60*1000?elapsedMillis:-1;
  return new PhoneState(kind,caller,elapsed);
 }
 private static String clean(String value){if(value==null)return "";String s=value.trim();return s.length()>80?"":s;}
}
