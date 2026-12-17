package kr.blackr.split.voice;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Pop-up card for a new Kakao i answer (weather, news, …). It slides over the split pages like the
 * 열선 / 통풍 pop-up and is not one of the pages (the user 2026-12-16). Built in the split process (hook).
 */
public final class VoiceAnswerCard extends LinearLayout {
    private final TextView title,subtitle,body,footer;private final ImageView image;
    private final int ink,muted;

    public VoiceAnswerCard(Context context,int surface){
        super(context);
        setOrientation(VERTICAL);setBackgroundColor(surface);setPadding(28,22,28,18);setClickable(true);
        boolean light=Color.red(surface)*299+Color.green(surface)*587+Color.blue(surface)*114>145000;
        ink=light?0xff162027:0xfff1f8f8;muted=(ink&0x00ffffff)|0xa8000000;
        title=text(context,24,ink,true);title.setSingleLine(true);addView(title,new LayoutParams(-1,-2));
        subtitle=text(context,16,muted,false);subtitle.setSingleLine(true);
        LayoutParams sub=new LayoutParams(-1,-2);sub.topMargin=6;addView(subtitle,sub);
        image=new ImageView(context);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setAdjustViewBounds(true);
        image.setContentDescription("음성 답변 그림");
        LayoutParams pic=new LayoutParams(-1,0,1);pic.topMargin=12;addView(image,pic);
        body=text(context,19,ink,false);body.setLineSpacing(4,1);
        LayoutParams words=new LayoutParams(-1,0,1);words.topMargin=12;addView(body,words);
        footer=text(context,13,muted,false);footer.setSingleLine(true);
        LayoutParams foot=new LayoutParams(-1,-2);foot.topMargin=8;addView(footer,foot);
        render(null);
    }
    private static TextView text(Context c,int sp,int color,boolean bold){
        TextView t=new TextView(c);t.setTextSize(TypedValue.COMPLEX_UNIT_SP,sp);t.setTextColor(color);t.setIncludeFontPadding(false);
        t.setEllipsize(TextUtils.TruncateAt.END);if(bold)t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);t.setGravity(Gravity.START);
        return t;
    }
    /** Bundle from the provider's "voice_answer_latest": title, subtitle, body, footer, image (PNG). */
    public void render(Bundle a){
        String t=a==null?"":a.getString("title",""),s=a==null?"":a.getString("subtitle",""),b=a==null?"":a.getString("body",""),f=a==null?"":a.getString("footer","");
        title.setText(t.isEmpty()?"음성 답변":t);
        subtitle.setText(s);subtitle.setVisibility(s.isEmpty()?GONE:VISIBLE);
        Bitmap picture=null;byte[] png=a==null?null:a.getByteArray("image");
        if(png!=null&&png.length>0){try{picture=BitmapFactory.decodeByteArray(png,0,png.length);}catch(RuntimeException|OutOfMemoryError ignored){picture=null;}}
        image.setImageBitmap(picture);image.setVisibility(picture==null?GONE:VISIBLE);
        body.setText(b);body.setVisibility(b.isEmpty()?GONE:VISIBLE);
        body.setMaxLines(picture!=null?3:8);
        LayoutParams words=(LayoutParams)body.getLayoutParams();
        // With a picture the words take only what they need.
        words.height=picture!=null?-2:0;words.weight=picture!=null?0:1;body.setLayoutParams(words);
        footer.setText(f);
    }
}
