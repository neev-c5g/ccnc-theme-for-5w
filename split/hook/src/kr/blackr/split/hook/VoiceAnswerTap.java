package kr.blackr.split.hook;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;

/**
 * Reads the stock Kakao i answer card (fragment_amoeba_kakao_view_template: weather picture,
 * location, provider, dictation) off the voice screen and hands it to the custom split's
 * "음성 답변" page (2026-12-16, the user: "날씨답변 … 분할화면 커스텀으로"). Read only: the stock
 * screen is not changed. UI thread of com.mobis.voicehandler.
 */
final class VoiceAnswerTap {
    private static final Uri CONFIG=Uri.parse("content://kr.blackr.customsplit.config");
    private static final String PACKAGE="com.mobis.voicehandler";
    /** Visible content block of the template → category of the answer. */
    private static final String[][] BLOCKS={
        {"image_content_layout","image"},{"lotto_image_content_layout","lotto"},{"slot_filling_content_layout","text"},
        {"kakaoi_view_template_date","date"},{"kakaoi_view_template_time","time"},{"kakaoi_view_template_stock","stock"},
        {"kakaoi_view_template_market","market"},{"kakaoi_view_template_sports","sports"},{"kakaoi_view_template_lotto","lotto"}};
    private final Activity activity;
    private String sentKey;private long seenAt;private String seenKey;private boolean sending;

    VoiceAnswerTap(Activity activity){this.activity=activity;}
    /** True once an answer card was read off the stock screen and handed to the split in this voice session. */
    boolean sent(){return handed;}
    /** The stock answer screen is up, whether or not anything on it could be handed over yet (its picture comes seconds later). */
    boolean seen(){return seen;}
    private boolean seen;
    private boolean handed;

    // From the stock logger (com.mobis.voicehandler.util.g.i): spoken answer and card title.
    private static volatile String heardTts,heardTitle,heardSubtitle;private static volatile long heardAt;
    private static boolean logHooked;
    static void installLog(ClassLoader loader){
        if(logHooked || loader==null)return;
        try{
            Class<?> log=Class.forName("com.mobis.voicehandler.util.g",false,loader);
            java.lang.reflect.Method i=log.getDeclaredMethod("i",String.class,String.class);
            Bridge.hookMethod(i,new MethodHook(){@Override protected void beforeHookedMethod(Param p){
                try{if(p.args!=null && p.args.length==2 && p.args[1] instanceof String)heard(p.args[0] instanceof String?(String)p.args[0]:"",(String)p.args[1]);}
                catch(RuntimeException | LinkageError ignored){}
            }});
            logHooked=true;
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitVoice","answer log unavailable: "+failure);}
    }
    /** Package-private for the host test. */
    static void heard(String tag,String message){
        if("VoiceMain".equals(tag) && message.startsWith("VRM_SERVICE_STATUS_SERVER_PARTIAL_RESULT, JSON: ") && message.contains("\"ttsText\"")){
            try{
                org.json.JSONObject o=new org.json.JSONObject(message.substring(message.indexOf('{')));
                String tts=o.getJSONObject("vrActionResult").getJSONObject("cpActionData").optString("ttsText","").trim();
                if(!tts.isEmpty()){heardTts=tts;heardAt=SystemClock.uptimeMillis();}
            }catch(org.json.JSONException ignored){}
        }else if("FeatureKakaoPlayer".equals(tag) && message.startsWith("setViewTemplateJson -> mViewTemplateJson : szTitle ")){
            String rest=message.substring("setViewTemplateJson -> mViewTemplateJson : szTitle ".length());
            int cut=rest.indexOf(", szSubTitle = ");
            heardTitle=(cut<0?rest:rest.substring(0,cut)).trim();
            heardSubtitle=cut<0?"":rest.substring(cut+", szSubTitle = ".length()).trim();
            heardAt=SystemClock.uptimeMillis();
        }
    }
    static String heardTts(){return fresh()?heardTts:null;}
    static String heardTitle(){return fresh()?heardTitle:null;}
    static String heardSubtitle(){return fresh()?heardSubtitle:null;}
    private static boolean fresh(){return heardAt!=0 && SystemClock.uptimeMillis()-heardAt<20000;}

    /** hidden: the stock root the voice skin made invisible (the card is still laid out under it). */
    void observe(View decor,View hidden){
        View template=find(decor,"kakaoi_view_template");
        if(template!=null && !shown(template,hidden))template=null;
        String category="";View block=null;
        for(String[] b:BLOCKS){View v=find(decor,b[0]);if(v!=null && shown(v,hidden)){category=b[1];block=v;break;}}
        // Stock, market, date, time, sports and lotto answers are their own layouts (fragment_amoeba_kakao_view_template_stock
        // …, read from the car's voice app 2026-12-18): their block is not inside "kakaoi_view_template", so it counts alone.
        if(template==null && block==null){seenKey=null;return;}
        seen=true;
        if(block==null)block=template;
        java.util.LinkedHashMap<String,String> texts=new java.util.LinkedHashMap<String,String>();
        collect(block,texts);
        Bitmap picture=picture(block);
        // "image" with a weather provider line is the weather card.
        String provider=first(texts,"provider_weather","provider","provider_slotfilling");
        if("image".equals(category) && texts.containsKey("provider_weather"))category="weather";
        String subtitle=first(texts,"local_information","lotto_title");
        String body=first(texts,"dictation_result");
        // The figure of the answer (price and change, time, date) goes on the large line of the card.
        String figure="";
        if("stock".equals(category)){
            figure=(first(texts,"stock_point")+"   "+first(texts,"stock_delta")).trim();
            texts.remove("stock_point");texts.remove("stock_delta");
        }else if("time".equals(category)){figure=first(texts,"time_digit");texts.remove("time_digit");}
        String ownTitle=first(texts,"stock_title","time_title");
        texts.remove("stock_title");texts.remove("time_title");
        if(body.isEmpty())body=others(texts);
        String title=heardTitle();
        if((title==null || title.isEmpty()) && !ownTitle.isEmpty())title=ownTitle;
        if(!figure.isEmpty()){if(subtitle.isEmpty())subtitle=figure;else subtitle=figure+"   "+subtitle;}
        if(title==null || title.isEmpty())title="weather".equals(category)?"오늘 날씨":"";
        if(subtitle.isEmpty() && heardSubtitle()!=null)subtitle=heardSubtitle();
        // The spoken answer reads better than the dictation line ("날씨 알려줘").
        String tts=heardTts();
        if(tts!=null && !tts.isEmpty())body=tts;
        String key=category+"|"+subtitle+"|"+body+"|"+provider+"|"+(picture==null?0:System.identityHashCode(picture));
        long now=SystemClock.uptimeMillis();
        // Send once the card has settled for 300 ms (the picture arrives a moment after the words).
        if(!key.equals(seenKey)){seenKey=key;seenAt=now;return;}
        if(now-seenAt<150 || key.equals(sentKey) || sending)return;
        sentKey=key;
        if(texts.isEmpty() && picture==null)return;
        // Only the provider line so far (the weather card before its picture and words): nothing worth a card yet.
        if(picture==null && body.isEmpty() && subtitle.isEmpty())return;
        android.util.Log.i("CustomSplitVoice","answer card "+category+" texts="+texts.keySet()+" picture="+(picture!=null));
        send(activity.getApplicationContext(),category,title,subtitle,body,provider,picture);
    }

    private void send(final Context app,String category,String title,String subtitle,String body,String provider,Bitmap picture){
        final Bundle b=new Bundle();
        b.putString("category",category);b.putString("title",title);b.putString("subtitle",subtitle);b.putString("body",body);b.putString("provider",provider);
        final Bitmap source=picture;
        sending=true;handed=true;
        new Thread(new Runnable(){public void run(){
            try{
                if(source!=null && !source.isRecycled()){
                    Bitmap scaled=source;
                    int w=source.getWidth(),h=source.getHeight();
                    if(w>560){scaled=Bitmap.createScaledBitmap(source,560,Math.max(1,h*560/w),true);}
                    java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
                    scaled.compress(Bitmap.CompressFormat.PNG,100,out);
                    if(out.size()<=900*1024)b.putByteArray("image",out.toByteArray());
                }
                app.getContentResolver().call(CONFIG,"voice_answer",null,b);
            }catch(RuntimeException | OutOfMemoryError failure){android.util.Log.w("CustomSplitVoice","answer send failed: "+failure);}
            finally{activity.runOnUiThread(new Runnable(){public void run(){sending=false;}});}
        }},"CustomSplitVoiceAnswer").start();
    }

    private void collect(View v,java.util.Map<String,String> out){
        if(v.getVisibility()!=View.VISIBLE)return;
        if(v instanceof TextView){
            CharSequence t=((TextView)v).getText();
            if(!TextUtils.isEmpty(t)){String n=name(v);if(n.isEmpty())n="text"+out.size();if(!out.containsKey(n))out.put(n,t.toString().trim());}
        }
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)collect(g.getChildAt(i),out);}
    }
    /** The biggest shown picture in the block (the Kakao weather card is ~600 px wide). */
    private static Bitmap picture(View v){
        if(v.getVisibility()!=View.VISIBLE)return null;
        Bitmap best=null;
        if(v instanceof ImageView){
            Drawable d=((ImageView)v).getDrawable();
            if(d instanceof BitmapDrawable){Bitmap b=((BitmapDrawable)d).getBitmap();if(b!=null && !b.isRecycled() && b.getWidth()>=160 && b.getHeight()>=80)best=b;}
        }
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){Bitmap c=picture(g.getChildAt(i));if(c!=null && (best==null || c.getWidth()*c.getHeight()>best.getWidth()*best.getHeight()))best=c;}}
        return best;
    }
    private static boolean shown(View v,View hidden){
        View c=v;
        while(c!=null){
            if(c!=hidden && c.getVisibility()!=View.VISIBLE)return false;
            Object parent=c.getParent();
            if(!(parent instanceof View))return c.getWindowToken()!=null;
            c=(View)parent;
        }
        return false;
    }
    private static String first(java.util.Map<String,String> m,String... keys){for(String k:keys){String v=m.get(k);if(v!=null && !v.isEmpty())return v;}return "";}
    private static String others(java.util.Map<String,String> m){
        StringBuilder s=new StringBuilder();
        for(java.util.Map.Entry<String,String> e:m.entrySet()){
            String k=e.getKey();
            if(k.startsWith("provider") || k.equals("local_information") || k.equals("lotto_title"))continue;
            if(s.length()>0)s.append('\n');s.append(e.getValue());
        }
        return s.toString();
    }
    private View find(View from,String idName){int id=activity.getResources().getIdentifier(idName,"id",PACKAGE);return id==0?null:from.findViewById(id);}
    private String name(View view){try{return view.getId()==View.NO_ID?"":activity.getResources().getResourceEntryName(view.getId());}catch(RuntimeException e){return "";}}
}
