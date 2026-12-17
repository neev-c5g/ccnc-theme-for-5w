#!/usr/bin/env python3
"""Exercise window placement/restore failures without loading Android on a host JVM."""
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT.parent / '.tools/java-build/jdk-17.0.21+9/Contents/Home/bin'
FILES = {
 'android/view/View.java': 'package android.view; public class View {}',
 'android/view/Gravity.java': 'package android.view; public class Gravity { public static final int LEFT=3,TOP=48; }',
 'android/view/WindowManager.java': '''package android.view;
 public interface WindowManager {
  void updateViewLayout(View v, LayoutParams p);
  public static class LayoutParams {
   public static final int FLAG_NOT_FOCUSABLE=8; public int type,width,height,gravity,x,y,flags; private CharSequence title="";
   public CharSequence getTitle(){return title;} public void setTitle(CharSequence t){title=t;}
   public void copyFrom(LayoutParams p){type=p.type;width=p.width;height=p.height;gravity=p.gravity;x=p.x;y=p.y;flags=p.flags;title=p.title;}
  }
 }''',
 'dev/neev/ccnc_media/WindowTest.java': '''package dev.neev.ccnc_media;
 import android.view.*;
 public class WindowTest {
  static class WM implements WindowManager { LayoutParams last; int calls; boolean fail;
   public void updateViewLayout(View v,LayoutParams p){ calls++; if(fail)throw new IllegalStateException(); last=p; } }
  static void check(boolean b){if(!b)throw new AssertionError();}
  public static void main(String[] unused){
   SurroundWindowController c=new SurroundWindowController(); View v=new View(); WM wm=new WM();
   WindowManager.LayoutParams orig=new WindowManager.LayoutParams(); orig.type=2035; orig.setTitle("AvmCamera");
   orig.width=1920;orig.height=720;orig.gravity=0;orig.x=0;orig.y=0;orig.flags=115;
   WindowManager.LayoutParams other=new WindowManager.LayoutParams(); other.type=2035;other.setTitle("other");
   check(!c.attach(v,wm,other)); check(c.attach(v,wm,orig));
   SurroundGeometry g=SurroundGeometry.create(1920,720,1280,0,1920,720);
   check(c.place(g));check(wm.last.x==1280 && wm.last.width==640 && wm.last.flags==123);
   check(!c.place(g)); wm.fail=true;check(!c.restore()); wm.fail=false;check(c.restore());
   check(wm.last.width==1920 && wm.last.height==720 && wm.last.flags==115);
   check(c.place(g)); c.removed(new View());check(c.restore());
   check(c.place(g));c.removed(v);check(c.restore());check(!c.place(g));
   System.out.println("camera window placement and recovery checks passed");
  }
 }'''
}
with tempfile.TemporaryDirectory() as temp:
    base = Path(temp)
    for name, text in FILES.items():
        target = base / name
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(text)
    out = base / 'out'
    out.mkdir()
    source = ROOT / 'src/dev/neev/ccnc_media'
    subprocess.run([str(JAVA / 'javac'), '-d', str(out), *map(str, base.rglob('*.java')),
                    str(source / 'SurroundGeometry.java'), str(source / 'SurroundWindowController.java')], check=True)
    subprocess.run([str(JAVA / 'java'), '-cp', str(out), 'dev.neev.ccnc_media.WindowTest'], check=True)
