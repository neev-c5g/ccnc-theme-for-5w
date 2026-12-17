package dev.neev.ccnc_media;

/** Gate only: a setting or panel heartbeat alone does not prove that a bar is usable. */
final class OtherAppBarPolicy {
 enum Foreground { SUPPORTED, PRIORITY, UNKNOWN }
 private OtherAppBarPolicy() {}
 static boolean allowed(boolean option, boolean panelActive, boolean splitOpen,
                        Foreground foreground, boolean windowAndInputVerified) {
  return option && panelActive && splitOpen && foreground == Foreground.SUPPORTED
      && windowAndInputVerified;
 }
}
