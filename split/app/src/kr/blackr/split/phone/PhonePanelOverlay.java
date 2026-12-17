package kr.blackr.split.phone;

import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/** Temporarily replaces a page host with a phone view and restores the page afterward. */
public final class PhonePanelOverlay {
 public interface PageLifecycle { void setVisible(boolean visible); }
 private final FrameLayout host;private final View phone;private final PageLifecycle page;
 private boolean showing;
 public PhonePanelOverlay(FrameLayout host,View phone,PageLifecycle page){if(host==null||phone==null||page==null)throw new IllegalArgumentException();this.host=host;this.phone=phone;this.page=page;}
 public boolean show(){
  if(showing)return phone.getParent()==host;
  if(phone.getParent()!=null)return false;
  try{page.setVisible(false);host.addView(phone,new FrameLayout.LayoutParams(-1,-1));showing=true;return true;}
  catch(RuntimeException e){if(phone.getParent()==host)host.removeView(phone);page.setVisible(true);return false;}
 }
 public void hide(){if(!showing)return;showing=false;if(phone.getParent()==host)host.removeView(phone);page.setVisible(true);}
 /** Detach without reviving pages when the containing panel is closing. */
 public void close(){if(!showing)return;showing=false;if(phone.getParent()==host)host.removeView(phone);}
 public boolean isShowing(){return showing&&phone.getParent()==host;}
}
