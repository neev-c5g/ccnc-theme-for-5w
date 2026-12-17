package dev.neev.ccnc_media;

/** Correlation candidate only; not a confirmed front-sensor signal. */
final class SurroundFrontEvidence {
 private long warningAt=-1; private boolean warning; private boolean candidate;
 synchronized void warning(int type,int status,long now) {
  if(type!=10)return;
  if(status==1 && now>=0){warning=true;warningAt=now;}
  else {warning=false;warningAt=-1;candidate=false;}
 }
 synchronized void view(int mode,long now) {
  if(mode!=3){candidate=false;if(mode==1){warning=false;warningAt=-1;}return;}
  candidate=warning && warningAt>=0 && now>=warningAt && now-warningAt<=1500;
 }
 synchronized boolean candidate(){return candidate;}
 synchronized void reset(){warning=false;warningAt=-1;candidate=false;}
}
