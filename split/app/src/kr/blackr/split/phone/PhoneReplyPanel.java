package kr.blackr.split.phone;

import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/** Phone view plus an inline quick-reply chooser. Sending is delegated to a verified sender. */
public final class PhoneReplyPanel extends FrameLayout {
 public interface Sender { void send(String message); }
 private final PhoneCard phone;private final LinearLayout replies;private Sender sender;private boolean choosing;
 public PhoneReplyPanel(Context context,boolean light){
  super(context);phone=new PhoneCard(context,light);addView(phone,new FrameLayout.LayoutParams(-1,-1));
  replies=new LinearLayout(context);replies.setOrientation(LinearLayout.VERTICAL);replies.setBackgroundColor(light?0xfff3f5f5:0xff16212a);
  Button back=new Button(context);back.setText("뒤로");back.setOnClickListener(new View.OnClickListener(){public void onClick(View v){showPhone();}});replies.addView(back,new LinearLayout.LayoutParams(-1,-2));
  QuickReplyList list=new QuickReplyList(context,light,new QuickReplyList.Listener(){public void onSelect(String message){Sender current=sender;if(current!=null)current.send(message);}});replies.addView(list,new LinearLayout.LayoutParams(-1,0,1));
 }
 public PhoneCard phone(){return phone;}
 public void setSender(Sender sender){this.sender=sender;if(sender==null&&choosing)showPhone();}
 /** Returns false until a sender and its phone session have been validated. */
 public boolean showReplies(){if(sender==null)return false;if(choosing)return true;if(replies.getParent()!=null)return false;phone.setVisibility(View.GONE);addView(replies,new FrameLayout.LayoutParams(-1,-1));choosing=true;return true;}
 public void showPhone(){if(!choosing)return;choosing=false;if(replies.getParent()==this)removeView(replies);phone.setVisibility(View.VISIBLE);}
 public void close(){sender=null;showPhone();}
}
