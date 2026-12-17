package dev.neev.ccnc.settings;

import android.app.*;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.util.*;
import dev.neev.ccnc_media.RouteButtonPalette;

public final class SettingsActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout rows,root,header,previewDock;
    private int textColor,surface;
    private TextView heading(String value,int size){
        TextView t=new TextView(this);t.setText(value);t.setTextColor(textColor);t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,size);
        t.setGravity(Gravity.CENTER_VERTICAL);return t;
    }
    private boolean previewLight;
    private String connections=""; 
    @Override protected void onResume(){
        super.onResume();
        String split="미연결",rail="미연결";
        android.net.Uri uri=android.net.Uri.parse("content://kr.blackr.customsplit.config");
        if(getPackageManager().resolveContentProvider(uri.getAuthority(),0)!=null){
            split=rail="확인 불가";
            try{
                Bundle state=getContentResolver().call(uri,"theme_settings_connections",null,null);
                if(state!=null && state.containsKey("split") && state.containsKey("rail")){
                    split=state.getBoolean("split")?"연결됨":"미연결";
                    rail=state.getBoolean("rail")?"연결됨":"미연결";
                }
            }catch(RuntimeException unavailable){ /* Older split versions do not expose the settings status. */ }
        }
        connections="분할화면 위젯 "+split+"    ·    공조바 "+rail;
        render();
    }
    private static final String[] ACTIONS={"none","apps","favorite","control","warm"};
    private static final String[] TARGETS={"Apps","설정","미디어 재생·일시정지","특정 앱"};
    private static final String[] COLORS={"#FFD99C","#72D5F5","#82DFC1","#B79AF4","#F39DAD","#FFFFFF"};
    private static final String[] NAMES={"샌드","스카이","민트","라벤더","로즈","화이트"};
    @Override public void onCreate(Bundle state){
        super.onCreate(state);prefs=getSharedPreferences(ThemeSettings.FILE,0);
        previewLight=state!=null?state.getBoolean("light"):(getResources().getConfiguration().uiMode&48)==16;
        if(getActionBar()!=null)getActionBar().hide();
        root=new LinearLayout(this);root.setOrientation(1);root.setPadding(32,12,32,12);
        header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);root.addView(header,-1,62);
        ScrollView scroll=new ScrollView(this);rows=new LinearLayout(this);rows.setOrientation(1);
        scroll.addView(rows);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        previewDock=new LinearLayout(this);previewDock.setOrientation(1);root.addView(previewDock);
        setContentView(root);render();
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putBoolean("light",previewLight);}
    private void store(String key,String value){
        synchronized(ThemeSettings.class){prefs.edit().putString(key,value).apply();}
        getContentResolver().notifyChange(ThemeSettings.URI,null);render();
    }
    private String read(String key,String def){return prefs.getString(key,def);}
    private Button control(String label,Runnable click){
        Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(textColor);
        b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,23);b.setBackgroundColor(surface);
        b.setPadding(20,0,20,0);b.setOnClickListener(v->click.run());return b;
    }
    private void button(String label,Runnable click){
        String[] parts=label.split(" · ",2);LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(heading(parts[0],24),new LinearLayout.LayoutParams(0,-1,1));
        row.addView(control(parts.length==2?parts[1]:label,click),new LinearLayout.LayoutParams(450,48));
        rows.addView(row,-1,64);
    }
    interface Selection{void pick(int index);}
    private boolean isLightUi(){return (getResources().getConfiguration().uiMode&48)==16;}
    private AlertDialog.Builder dialogBuilder(){
        return new AlertDialog.Builder(this,isLightUi()?AlertDialog.THEME_HOLO_LIGHT:AlertDialog.THEME_HOLO_DARK);
    }
    private void choice(String title,String[] labels,int current,Selection listener){
        AlertDialog.Builder builder=dialogBuilder();
        final int foreground=isLightUi()?0xff21343d:0xffecf1f3;
        ArrayAdapter<String> choices=new ArrayAdapter<String>(builder.getContext(),android.R.layout.simple_list_item_single_choice,android.R.id.text1,labels){
            @Override public android.view.View getView(int position,android.view.View convert,android.view.ViewGroup parent){
                android.view.View row=super.getView(position,convert,parent);
                TextView text=(TextView)row.findViewById(android.R.id.text1);
                if(text!=null)text.setTextColor(foreground);
                return row;
            }
        };
        builder.setTitle(title).setSingleChoiceItems(choices,current,(d,i)->{d.dismiss();listener.pick(i);}).setNegativeButton("취소",null).show();
    }
    private int index(String[] values,String current){return Arrays.asList(values).indexOf(current);}
    private void pickApp(String key,boolean swipe){
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps=getPackageManager().queryIntentActivities(query,0);
        Collections.sort(apps,new ResolveInfo.DisplayNameComparator(getPackageManager()));
        String[] labels=new String[apps.size()];for(int i=0;i<labels.length;i++)labels[i]=apps.get(i).loadLabel(getPackageManager()).toString();
        choice("특정 앱",labels,-1,i->{ResolveInfo app=apps.get(i);
            String component=new ComponentName(app.activityInfo.packageName,app.activityInfo.name).flattenToString();
            synchronized(ThemeSettings.class){SharedPreferences.Editor edit=prefs.edit().putString(key,component);if(swipe)edit.putString("mode","favorite");edit.apply();}
            getContentResolver().notifyChange(ThemeSettings.URI,null);render();
        });
    }
    private void pickColor(String key,boolean light){
        String saved=read(key+"-last",light?"#50616D":"#26343E");
        int initial=Color.parseColor(saved);
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(32,12,32,12);
        TextView sample=new TextView(this);sample.setGravity(Gravity.CENTER);box.addView(sample,-1,64);
        int[] channels={Color.red(initial),Color.green(initial),Color.blue(initial)};
        Runnable refresh=()->{int rgb=Color.rgb(channels[0],channels[1],channels[2]);sample.setBackgroundColor(rgb);
            sample.setText(String.format(Locale.ROOT,"#%06X",rgb&0xffffff));sample.setTextColor(ink(rgb));};
        String[] names={"빨강","초록","파랑"};
        for(int i=0;i<3;i++){final int channel=i;TextView label=new TextView(this);label.setText(names[i]);label.setTextColor(isLightUi()?0xff21343d:0xffecf1f3);box.addView(label);
            SeekBar slider=new SeekBar(this);slider.setContentDescription(names[i]);slider.setMax(255);slider.setProgress(channels[i]);box.addView(slider);
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(SeekBar b,int value,boolean user){channels[channel]=value;refresh.run();}
                public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){}
            });
        }
        refresh.run();
        dialogBuilder().setTitle("유저 커스텀 색상").setView(box).setNegativeButton("취소",null)
            .setPositiveButton("적용",(dialog,which)->{String hex=sample.getText().toString();prefs.edit().putString(key+"-last",hex).apply();previewLight=light;store(key,hex);}).show();
    }
    private int ink(int bg){
        double l=0;double[] weights={.2126,.7152,.0722};
        for(int i=0;i<3;i++){double v=(bg>>(16-8*i)&255)/255.;l+=weights[i]*(v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4));}
        return l>.179?0xff121619:Color.WHITE;
    }
    private void render(){
        rows.removeAllViews();header.removeAllViews();previewDock.removeAllViews();
        boolean day=(getResources().getConfiguration().uiMode&48)==16;
        textColor=day?0xff21343d:0xffecf1f3;surface=day?0xffcedcdf:0xff344650;
        root.setBackgroundColor(day?0xffe8eef0:0xff19242b);
        header.addView(heading("ccNC 테마 설정",32),new LinearLayout.LayoutParams(0,-1,1));
        TextView status=heading(connections,19);rows.addView(status,-1,38);
        String mode=previewLight?"라이트":"블랙";
        String palette=read(previewLight?"palette-light":"palette-dark","ccnc");
        int color=Color.parseColor(read("progress-color",COLORS[0]));
        header.addView(control(mode+" 모드 미리보기",()->{previewLight=!previewLight;render();}));
        // Drawn with the installed theme's own geometry, icons, fonts and colors (BarPreview).
        dev.neev.ccnc_media.BarPreview preview=new dev.neev.ccnc_media.BarPreview(this);
        preview.setContentDescription("하단바 미리보기");
        preview.setTheme(previewLight,palette,color);
        boolean right="RIGHT".equals(read("route_button_style","STOCK"));
        String shortcutTarget=read("route_button_target","Apps");
        android.graphics.drawable.Drawable appIcon=null;
        if(right&&!Arrays.asList(TARGETS).contains(shortcutTarget))try{
            ComponentName component=ComponentName.unflattenFromString(shortcutTarget);
            appIcon=component==null?getPackageManager().getApplicationIcon(shortcutTarget):getPackageManager().getActivityIcon(component);
        }catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
        preview.setShortcut(right,shortcutTarget,appIcon);
        final boolean pleosVolume="pleos".equals(ui("voice_style",ui("style","pleos")));
        Runnable hideVolume=()->preview.setVolume(false,pleosVolume);
        header.addView(control("볼륨창 미리보기",()->{preview.removeCallbacks(hideVolume);preview.setVolume(true,pleosVolume);preview.postDelayed(hideVolume,2000);}));
        header.addView(control("닫기",this::finish));
        previewDock.addView(heading("하단바 미리보기",18),-1,32);previewDock.addView(preview,-1,-2);
        for(boolean light:new boolean[]{true,false}){
            String key=light?"palette-light":"palette-dark", title=(light?"라이트":"블랙")+" 모드 배경";
            String value=read(key,"ccnc");int pos=value.startsWith("#")?2:("5w".equals(value)?1:0);
            String[] options={"ccNC","5W","유저 커스텀"};
            button(title+" · "+options[pos],()->choice(title,options,pos,i->{if(i==2)pickColor(key,light);else{previewLight=light;store(key,i==0?"ccnc":"5w");}}));
        }
        int col=Math.max(0,index(COLORS,read("progress-color",COLORS[0])));
        button("재생바 색상 · "+NAMES[col],()->choice("재생바 색상",NAMES,col,i->store("progress-color",COLORS[i])));
        boolean enabled="RIGHT".equals(read("route_button_style","STOCK"));
        Switch shortcut=new Switch(this);
        shortcut.setTextColor(textColor);shortcut.setText("우측 원형 버튼 추가");shortcut.setChecked(enabled);rows.addView(shortcut);
        shortcut.setOnCheckedChangeListener((v,on)->store("route_button_style",on?"RIGHT":"STOCK"));
        if(enabled){
            String target=read("route_button_target","Apps");
            int t=index(TARGETS,target);
            String[] labels={"Apps","Setting","미디어 재생/일시정지","선택 App 바로가기"};
            button("버튼 동작 · "+labels[t<0?3:t],()->choice("버튼 동작",labels,t<0?3:t,i->{
                if(i==3)pickApp("route_button_target",false);else store("route_button_target",TARGETS[i]);
            }));
        }
        uiRows();
        String[] gestures={"사용 안 함","Apps","특정 앱","미디어 재생·일시정지","열선 / 통풍"};
        int g=Math.max(0,index(ACTIONS,read("mode","warm")));button("하단 중앙 스와이프 · "+gestures[g],()->choice("하단 중앙 스와이프",gestures,g,i->{if(i==2)pickApp("favorite",true);else store("mode",ACTIONS[i]);}));
    }

    // ccNC / Pleos style and black / white / auto screen mode. The custom split mod owns both
    // values when it is installed (its settings show the same two choices); otherwise they
    // are kept here and the theme reads them through ThemeSettings "ui".
    private static final android.net.Uri SPLIT=android.net.Uri.parse("content://kr.blackr.customsplit.config");
    private static final String[] STYLES={"ccnc","pleos"}, MODES={"auto","black","white"};
    private boolean splitInstalled(){return getPackageManager().resolveContentProvider(SPLIT.getAuthority(),0)!=null;}
    private String ui(String key,String def){
        if(splitInstalled())try{
            Bundle state=getContentResolver().call(SPLIT,"voice_skin",null,null);
            if(state!=null&&state.getString(key)!=null)return state.getString(key);
        }catch(RuntimeException unavailable){}
        return read("ui-"+key,def);
    }
    private void storeUi(String key,String value){
        synchronized(ThemeSettings.class){prefs.edit().putString("ui-"+key,value).apply();}
        if(splitInstalled())try{
            Bundle request=new Bundle();request.putString(key,value);
            getContentResolver().call(SPLIT,"set_ui",null,request);
        }catch(RuntimeException old){
            Toast.makeText(this,"분할화면 모드가 이 설정을 받지 못했어요. 분할화면 설정에서 바꾸거나 분할화면을 업데이트하세요.",Toast.LENGTH_LONG).show();
        }
        getContentResolver().notifyChange(ThemeSettings.URI,null);render();
    }
    private void uiRows(){
        String[] styles={"ccNC","Pleos"}, modes={"자동 (차량 주야간)","블랙","화이트"};
        // The app drawer and voice recognition each have their own style (both default to Pleos).
        int dr=Math.max(0,index(STYLES,ui("drawer_style","pleos")));
        button("앱서랍 스타일 · "+styles[dr],()->choice("앱서랍 스타일",styles,dr,i->storeUi("drawer_style",STYLES[i])));
        int v=Math.max(0,index(STYLES,ui("voice_style",ui("style","pleos"))));
        button("음성인식 스타일 · "+styles[v],()->choice("음성인식 스타일",styles,v,i->storeUi("voice_style",STYLES[i])));
        int m=Math.max(0,index(MODES,ui("mode","auto")));
        button("화면 모드 · "+modes[m],()->choice("화면 모드",modes,m,i->storeUi("mode",MODES[i])));
    }
}
