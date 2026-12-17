package dev.neev.edge;

/** Fail closed if another page is active or a widget is only partly visible. */
final class EdgeHandleSurroundGate {
 private EdgeHandleSurroundGate() {}
 static boolean selected(boolean open,int page,boolean provider,int width,int height,int visibleWidth,int visibleHeight) {
  return open && page==22 && provider && width>0 && height>0 && visibleWidth>0 && visibleHeight>0
   && visibleWidth<=width && visibleHeight<=height
   && (long)visibleWidth*10 >= (long)width*9 && (long)visibleHeight*10 >= (long)height*9;
 }
}
