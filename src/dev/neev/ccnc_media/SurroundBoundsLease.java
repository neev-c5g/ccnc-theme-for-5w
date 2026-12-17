package dev.neev.ccnc_media;

/** Short lease prevents stale panel positions surviving a closed or crashed host. */
final class SurroundBoundsLease {
 private static final long LIFE_MS=4000;
 private SurroundGeometry geometry; private long until;
 boolean update(long now,long sent,SurroundGeometry bounds) {
  if(sent<0 || now<sent || now-sent>1000 || bounds==null){clear();return false;}
  geometry=bounds;until=sent+LIFE_MS;return true;
 }
 SurroundGeometry get(long now){if(now<0 || now>=until){clear();return null;}return geometry;}
 long remaining(long now){return get(now)==null?0:until-now;}
 void clear(){geometry=null;until=0;}
}
