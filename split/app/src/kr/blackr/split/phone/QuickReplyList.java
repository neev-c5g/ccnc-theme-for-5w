package kr.blackr.split.phone;

import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Local quick-reply list. Selection never sends without a verified callback. */
public final class QuickReplyList extends ScrollView {
 public interface Listener { void onSelect(String message); }
 public static final String[] MESSAGES={"곧 전화 드릴게요", "지금 가는 중입니다", "도착해서 전화 드릴게요", "운전 중입니다", "통화할 수 없으니 문자로 보내주세요", "이메일로 보내주세요", "회의 중입니다", "잠시 후 전화 드릴게요", "무슨 일이에요?", "지금 어디세요?", "언제 도착하나요?"};
 public QuickReplyList(Context context,boolean light,final Listener listener){
  super(context);setFillViewport(true);setBackgroundColor(light?0xfff3f5f5:0xff16212a);
  LinearLayout rows=new LinearLayout(context);rows.setOrientation(LinearLayout.VERTICAL);addView(rows,new ScrollView.LayoutParams(-1,-2));
  for(final String text:MESSAGES){Button button=new Button(context);button.setText(text);button.setAllCaps(false);button.setEnabled(listener!=null);button.setOnClickListener(listener==null?null:new View.OnClickListener(){public void onClick(View v){listener.onSelect(text);}});rows.addView(button,new LinearLayout.LayoutParams(-1,-2));}
 }
}
