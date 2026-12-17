package com.android.phone.utils;
import android.view.Window;
/** Test fixture matching the observed popup shape, not the vehicle implementation. */
public class ab {
 private static ab vs;private boolean hA;private Window mWindow;private Manager aP;
 public ab(boolean active,Manager manager){hA=active;aP=manager;vs=this;}
 public ab(boolean active,Manager manager,Window window){this(active,manager);mWindow=window;}
 public static final class Manager {public boolean ringing;public int calls;public boolean bq(int state){calls++;return ringing&&state==4;}}
}
