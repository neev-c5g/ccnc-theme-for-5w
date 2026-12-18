package kr.blackr.split;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.Intent;
import android.content.ClipData;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.DragEvent;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import kr.blackr.split.addons.AddonDiscovery;
import kr.blackr.split.addons.AddonPager;
import kr.blackr.split.core.WidgetRegistry;

/** Settings for the independent split-panel host. */
public final class SettingsActivity extends Activity {
    private static final int BG=0xff121f28, CARD=0xff20323a, TEXT=0xffeff7f7, MUTED=0xffa9bec1, ACCENT=0xff77bbde;
    private SharedPreferences preferences;private WidgetRegistry registry;private LinearLayout disabledItems,enabledItems;
    private android.widget.Spinner mediaPageOption,climatePageOption;
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private GradientDrawable card(int color){GradientDrawable shape=new GradientDrawable();shape.setColor(color);shape.setCornerRadius(dp(12));return shape;}
    private TextView text(String value,int sp,int color){TextView view=new TextView(this);view.setText(value);view.setTextSize(sp);view.setTextColor(color);return view;}
    private Button button(String label){Button b=new Button(this);b.setText(label);b.setTextSize(15);b.setAllCaps(false);return b;}
    /** One setting per line: name on the left, choice on the right (2026-12-17: the list was too long to read). */
    private void row(LinearLayout parent,String label,View control){
        LinearLayout line=new LinearLayout(this);line.setOrientation(LinearLayout.HORIZONTAL);line.setGravity(Gravity.CENTER_VERTICAL);
        TextView name=text(label,15,TEXT);line.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        line.addView(control,new LinearLayout.LayoutParams(dp(250),dp(46)));
        parent.addView(line,new LinearLayout.LayoutParams(-1,dp(48)));
    }
    private void section(LinearLayout parent,String title){
        TextView t=text(title,13,ACCENT);t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setPadding(0,parent.getChildCount()==0?0:dp(10),0,dp(2));parent.addView(t);
    }
    private LinearLayout optionBox(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(10),dp(16),dp(10));box.setBackground(card(CARD));return box;
    }
    private android.widget.Spinner binaryOption(LinearLayout parent, String label, String off, String on,
                              final String key, boolean enabled) {
        android.widget.Spinner spinner = new android.widget.Spinner(this);
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, new String[]{off, on});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(enabled ? 1 : 0);
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int index, long id) {
                preferences.edit().putBoolean(key, index == 1).apply();
            }
        });
        row(parent,label,spinner);
        return spinner;
    }
    /** App drawer and voice recognition each have their own ccNC/Pleos look (the user 2026-12-16; keys shared with the theme). */
    private void partStyleOption(LinearLayout parent,String label,final String key){
        boolean pleos="pleos".equals(preferences.getString(key,"pleos"));
        android.widget.Spinner spinner=binaryOption(parent,label,"ccNC","Pleos",key+"-pleos",pleos);
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> p){}
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int index,long id){
                String next=index==1?"pleos":"ccnc";
                if(next.equals(preferences.getString(key,"pleos")))return;
                android.util.Log.i("CustomSplitUi","settings spinner "+key+"="+next);
                preferences.edit().putString(key,next).apply();
            }
        });
    }
    /** ccNC or Pleos look of the split widget and banners (the user 2026-12-16). */
    private void styleOption(LinearLayout parent){
        boolean pleos="pleos".equals(preferences.getString("ui-style","pleos"));previewCorner=pleos?24:10;
        android.widget.Spinner spinner=binaryOption(parent,"분할 위젯 · 알림 스타일","ccNC","Pleos","ui-style-pleos",pleos);
        styleSpinner=spinner;
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> p){}
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int index,long id){
                String next=index==1?"pleos":"ccnc";previewCorner=index==1?24:10;
                // Write only a real change (the first layout also calls this), and leave a trace in the log.
                if(next.equals(preferences.getString("ui-style","pleos")))return;
                android.util.Log.i("CustomSplitUi","settings spinner style="+next);
                preferences.edit().putString("ui-style",next).apply();
            }
        });
    }
    static volatile float previewCorner=10;
    private android.widget.Spinner styleSpinner,modeSpinner;
    /** Shared screen mode for this mod, the ccNC theme and other mods: auto (car setting), black, white. */
    private void modeOption(LinearLayout parent){
        final String[] values={"auto","black","white"};
        android.widget.Spinner spinner=new android.widget.Spinner(this);
        android.widget.ArrayAdapter<String> adapter=new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,new String[]{"자동 (차량 설정)","블랙","화이트"});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        String current=preferences.getString("ui-mode","auto");
        spinner.setSelection("black".equals(current)?1:"white".equals(current)?2:0);
        modeSpinner=spinner;
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> p){}
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int index,long id){
                if(values[index].equals(preferences.getString("ui-mode","auto")))return;
                android.util.Log.i("CustomSplitUi","settings spinner mode="+values[index]);
                preferences.edit().putString("ui-mode",values[index]).apply();
            }
        });
        row(parent,"화면 모드",spinner);
    }
    private void rebuildRegistry(){
        kr.blackr.split.addons.AddonAutoEnable.ensure(this,preferences);
        List<WidgetRegistry.Widget> widgets=new ArrayList<WidgetRegistry.Widget>();
        for(AddonDiscovery.Addon addon:AddonDiscovery.find(this))widgets.add(new WidgetRegistry.Widget(addon.key(),addon.title));
        String saved=preferences.getString("order","");List<String> order=saved.isEmpty()?new ArrayList<String>():Arrays.asList(saved.split(","));
        Set<String> enabled=preferences.getStringSet("enabled",new HashSet<String>());
        widgets.add(new WidgetRegistry.Widget("builtin/media","미디어"));
        widgets.add(new WidgetRegistry.Widget("builtin/climate","열선 / 통풍"));
        registry=new WidgetRegistry(widgets,order,enabled);
        registry.setEnabled("builtin/media",MediaOptions.page(preferences));
        registry.setEnabled("builtin/climate",preferences.getBoolean("climate-page",false));
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);preferences=getSharedPreferences("split-widgets",MODE_PRIVATE);PanelConfigProvider.defaultPleosOnce(preferences);BuiltinDefaults.ensure(preferences);
        rebuildRegistry();
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(20),dp(8),dp(20),dp(10));page.setBackgroundColor(BG);
        // 2026-12-17: title, tabs and the on/off switch share one row; the settings below get the height.
        LinearLayout header=new LinearLayout(this);header.setOrientation(LinearLayout.HORIZONTAL);header.setGravity(Gravity.CENTER_VERTICAL);page.addView(header,new LinearLayout.LayoutParams(-1,dp(52)));
        // One settings screen (the user 2026-12-18): "테마 설정" with the installed version under the title.
        LinearLayout titles=new LinearLayout(this);titles.setOrientation(LinearLayout.VERTICAL);titles.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading=text("테마 설정",20,TEXT);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);titles.addView(heading);
        TextView version=text("New Generation Theme "+BuildInfo.MOD_VERSION,11,MUTED);version.setContentDescription("설치된 버전 "+BuildInfo.MOD_VERSION);titles.addView(version);
        LinearLayout.LayoutParams headingParams=new LinearLayout.LayoutParams(-2,-2);headingParams.rightMargin=dp(18);header.addView(titles,headingParams);
        LinearLayout tabs=new LinearLayout(this);header.addView(tabs,new LinearLayout.LayoutParams(0,dp(48),1));
        LinearLayout columns=new LinearLayout(this);columns.setOrientation(LinearLayout.HORIZONTAL);LinearLayout.LayoutParams body=new LinearLayout.LayoutParams(-1,0,1);body.topMargin=dp(8);page.addView(columns,body);
        LinearLayout options=optionBox();LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,-1,6);left.rightMargin=dp(14);ScrollView optionsScroll=new ScrollView(this);optionsScroll.addView(options);columns.addView(optionsScroll,left);
        LinearLayout styleBox=optionBox();ScrollView styleScroll=new ScrollView(this);styleScroll.addView(styleBox);LinearLayout.LayoutParams styleParams=new LinearLayout.LayoutParams(0,-1,6);styleParams.rightMargin=dp(14);columns.addView(styleScroll,styleParams);
        LinearLayout noticeBox=optionBox();ScrollView noticeScroll=new ScrollView(this);noticeScroll.addView(noticeBox);LinearLayout.LayoutParams noticeParams=new LinearLayout.LayoutParams(0,-1,6);noticeParams.rightMargin=dp(14);columns.addView(noticeScroll,noticeParams);
        section(options,"분할 패널");
        android.widget.Switch active=new android.widget.Switch(this);active.setText("사용  ");active.setTextColor(TEXT);active.setTextSize(15);active.setChecked(preferences.getBoolean("panel-active",false));active.setOnClickListener(new View.OnClickListener(){public void onClick(View v){preferences.edit().putBoolean("panel-active",active.isChecked()).apply();}});LinearLayout.LayoutParams activeParams=new LinearLayout.LayoutParams(-2,-2);activeParams.leftMargin=dp(18);header.addView(active,activeParams);
        binaryOption(options,"둥근 모서리","끄기","켜기","rounded-panel",preferences.getBoolean("rounded-panel",true));
        CheckBox stockToggle=new CheckBox(this);stockToggle.setText("순정 화면 전환 버튼 표시");stockToggle.setTextColor(TEXT);stockToggle.setTextSize(16);stockToggle.setChecked(preferences.getBoolean("show-stock-button",true));stockToggle.setOnClickListener(new View.OnClickListener(){public void onClick(View v){preferences.edit().putBoolean("show-stock-button",((CheckBox)v).isChecked()).apply();}});options.addView(stockToggle);
        mediaPageOption=binaryOption(options, "미디어 표시", "사용 안 함", "사용", MediaOptions.PAGE, MediaOptions.page(preferences));
        climatePageOption=binaryOption(options, "열선 / 통풍 위젯", "사용 안 함", "사용", "climate-page", preferences.getBoolean("climate-page",false));
        section(noticeBox,"알림 표시 방식");
        noticeBox.addView(text("테마 배너를 고르면 순정 팝업 대신 화면 오른쪽 위에 배너 카드로 보여 줍니다. 분할 위젯이 접혀 있어도 뜹니다. 배너를 띄우지 못하면 순정 팝업이 그대로 나옵니다.",12,MUTED));
        binaryOption(noticeBox,"카플레이 알림","순정","테마 배너","notice-carplay",preferences.getBoolean("notice-carplay",true));
        binaryOption(noticeBox,"지능형 공기 순환 알림","순정","테마 배너","notice-smartvent",preferences.getBoolean("notice-smartvent",true));
        binaryOption(noticeBox,"운전자 위치 기억 알림","순정","테마 배너","notice-ims",preferences.getBoolean("notice-ims",true));
        binaryOption(noticeBox,"빌트인 캠 알림","순정","테마 배너","notice-builtincam",preferences.getBoolean("notice-builtincam",true));
        binaryOption(noticeBox,"음성인식 안내 알림","순정","테마 배너","notice-voice",preferences.getBoolean("notice-voice",true));
        binaryOption(noticeBox,"블루투스 연결·해제 알림","순정","테마 배너","notice-bluetooth",preferences.getBoolean("notice-bluetooth",true));
        binaryOption(noticeBox,"전화 안내 알림","순정","테마 배너","notice-phone",preferences.getBoolean("notice-phone",true));
        section(noticeBox,"카플레이 · 전화");
        binaryOption(noticeBox,"카플레이 연결 시 화면","그대로 두기","카플레이로 이동","carplay-auto-open",preferences.getBoolean("carplay-auto-open",false));
        binaryOption(noticeBox,"카플레이 · 안드로이드 오토 화면에서 분할 위젯 사용","끄기","사용","carplay-overlay",preferences.getBoolean("carplay-overlay",true));
        binaryOption(noticeBox,"전화 수신","분할 화면 전체","위쪽 배너 (받기·끊기)","call-banner",preferences.getBoolean("call-banner",true));
        section(styleBox,"스타일");
        // One look per element (the user 2026-12-18): ccNC / 5W / Pleos / 유저 커스텀 / 하단바와 연동.
        syncBarLook();
        lookOption(styleBox,"하단바 스타일","bar");
        lookOption(styleBox,"분할 위젯 스타일","split");
        lookOption(styleBox,"알림 스타일","notice");
        lookOption(styleBox,"음성인식 스타일","voice");
        lookOption(styleBox,"앱 서랍 스타일","drawer");
        previewCorner=Looks.pleos(preferences,"split")?24:10;
        binaryOption(styleBox,"음성인식 화면","순정","스타일에 맞춤","voice-skin",preferences.getBoolean("voice-skin",true));
        section(styleBox,"화면 모드");
        modeOption(styleBox);
        ScrollView railScroll=new ScrollView(this);
        LinearLayout railOptions=new LinearLayout(this);
        railOptions.setOrientation(LinearLayout.VERTICAL);railOptions.setPadding(dp(16),dp(12),dp(16),dp(12));railOptions.setBackground(card(CARD));
        railScroll.addView(railOptions);
        LinearLayout.LayoutParams railParams=new LinearLayout.LayoutParams(0,-1,6);railParams.rightMargin=dp(14);columns.addView(railScroll,railParams);
        binaryOption(railOptions, "우측 공조바", "사용 안 함", "사용", "climate-rail", preferences.getBoolean("climate-rail",false));
        railOptions.addView(text("공조바 배치",14,MUTED));
        android.widget.Spinner railPreset=new android.widget.Spinner(this);
        android.widget.ArrayAdapter<String> presetAdapter=new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,new String[]{"내 구성","겨울 추천","여름 추천"});
        presetAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);railPreset.setAdapter(presetAdapter);
        String savedPreset=preferences.getString("rail-preset","custom");railPreset.setSelection("winter".equals(savedPreset)?1:"summer".equals(savedPreset)?2:0);
        railPreset.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> parent){}
            public void onItemSelected(android.widget.AdapterView<?> parent,View view,int index,long id){
                String value=index==1?"winter":index==2?"summer":"custom";
                if(!value.equals(preferences.getString("rail-preset","custom")))preferences.edit().putString("rail-preset",value).apply();
            }
        });
        railOptions.addView(railPreset,new LinearLayout.LayoutParams(-1,dp(48)));
        final String[] cycles={"열선부터","통풍부터","열선만","통풍만"};
        int selectedCycle=preferences.getInt("seat-cycle",0);
        final Button cycleButton=button("시트 버튼 순서 · "+cycles[Math.max(0,Math.min(cycles.length-1,selectedCycle))]);railCycleButton=cycleButton;railOptions.addView(cycleButton);
        // Same own list as the other choices: the car's stock list dialog is unreadable (white on white).
        cycleButton.setOnClickListener(v->chooser("시트 버튼 순서",cycles,preferences.getInt("seat-cycle",0),index->{
            preferences.edit().putInt("seat-cycle",index).apply();cycleButton.setText("시트 버튼 순서 · "+cycles[index]);
        }));
        railCycleHelp=text("",14,MUTED);railOptions.addView(railCycleHelp);
        binaryOption(railOptions, "공조바로 하단바 덮기", "NO", "YES", "rail-covers-footer", preferences.getBoolean("rail-covers-footer",true));
        railOptions.addView(text("운전석과 조수석은 각각 2칸, 나머지 버튼은 1칸을 사용합니다.",14,MUTED));
        railItems=new LinearLayout(this);railItems.setOrientation(LinearLayout.VERTICAL);railOptions.addView(railItems);
        section(options,"열선 / 통풍 · 시계");
        android.widget.Spinner climateMode=new android.widget.Spinner(this);
        android.widget.ArrayAdapter<String> climateModes=new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,new String[]{"순정", "ccNC 스타일 팝업", "분할화면 위젯"});
        climateModes.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        climateMode.setAdapter(climateModes);
        String savedClimateMode=preferences.getString("climate-display","stock");
        climateMode.setSelection("popup".equals(savedClimateMode)?1:"split".equals(savedClimateMode)?2:0);
        climateMode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> parent) { }
            public void onItemSelected(android.widget.AdapterView<?> parent,View view,int index,long id){
                String value=index==1?"popup":index==2?"split":"stock";
                if(!value.equals(preferences.getString("climate-display","stock"))){previewClimateMode=value;preferences.edit().putString("climate-display",value).apply();}
            }
        });
        row(options,"열선 / 통풍 버튼 표시",climateMode);
        binaryOption(options, "하단바", "가리기", "가리지 않기", MediaOptions.KEEP_BAR, MediaOptions.keepBar(preferences));
        final android.widget.Spinner clock=new android.widget.Spinner(this);android.widget.ArrayAdapter<String> clockAdapter=new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,new String[]{"아날로그","디지털"});clockAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);clock.setAdapter(clockAdapter);clock.setSelection("digital".equals(preferences.getString("clock-style","analog"))?1:0);clock.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int i,long id){preferences.edit().putString("clock-style",i==1?"digital":"analog").apply();}});row(options,"시계 표시",clock);
        LinearLayout right=new LinearLayout(this);right.setOrientation(LinearLayout.VERTICAL);right.setPadding(dp(16),dp(12),dp(16),dp(10));right.setBackground(card(CARD));LinearLayout.LayoutParams rightParams=new LinearLayout.LayoutParams(0,-1,6);rightParams.rightMargin=dp(14);columns.addView(right,rightParams);
        TextView listTitle=text("위젯 선택 및 순서",18,TEXT);listTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);right.addView(listTitle);right.addView(text("길게 눌러 이동하거나 버튼으로 켜고 끄세요",13,MUTED));
        LinearLayout groups=new LinearLayout(this);groups.setOrientation(LinearLayout.HORIZONTAL);right.addView(groups,new LinearLayout.LayoutParams(-1,0,1));disabledItems=widgetColumn(groups,"사용 안 함",false);enabledItems=widgetColumn(groups,"사용 중",true);
        createPreview(columns);
        // 하단바 tab: what the separate ccNC theme settings app had (its values stay in that app; see barOptions).
        ScrollView barScroll=new ScrollView(this);barBox=optionBox();barScroll.addView(barBox);
        LinearLayout.LayoutParams barParams=new LinearLayout.LayoutParams(0,-1,6);barParams.rightMargin=dp(14);columns.addView(barScroll,columns.indexOfChild(railScroll)+1,barParams);
        barOptions();
        View[] pages={optionsScroll,styleScroll,noticeScroll,right,railScroll,barScroll};
        String[] labels={"화면","스타일","알림 · 전화","위젯","공조바","하단바"};
        for(int i=0;i<labels.length;i++){
            final int index=i;
            Button tab=button(labels[i]);tab.setPadding(0,0,0,0);tabs.addView(tab,new LinearLayout.LayoutParams(0,dp(46),1));
            tab.setOnClickListener(v->{
                // previewTab keeps its old meaning: 0 = panel settings, 1 = widget list, 2 = climate bar.
                previewTab=index==4?2:index==3?1:0;previewClimateMode=null;
                for(int k=0;k<pages.length;k++){
                    pages[k].setVisibility(k==index?View.VISIBLE:View.GONE);
                    Button item=(Button)tabs.getChildAt(k);item.setSelected(k==index);
                    item.setTextColor(k==index?ACCENT:TEXT);item.setBackground(card(k==index?CARD:BG));
                }
                refreshPreview();
            });
        }
        tabs.getChildAt(state==null?0:Math.max(0,Math.min(5,state.getInt("tab5")))).performClick();
        tabBar=tabs;setContentView(page);render();renderRailItems();preferences.registerOnSharedPreferenceChangeListener(preferenceListener);
    }
    private LinearLayout tabBar;
    private int previewTab;
    private String previewClimateMode;
    private FrameLayout previewHost;
    private PreviewFrame previewFrame;
    private AddonPager previewPager;
    private String previewSelectedKey;
    private TextView previewTitle,previewStatus;
    private Button previewPrevious,previewNext;
    private LinearLayout previewNavigation;
    private TextView previewHeading;
    private Button previewZoom;
    private LinearLayout railItems;
    private Button railCycleButton;
    private TextView railCycleHelp;
    private final SharedPreferences.OnSharedPreferenceChangeListener preferenceListener=(prefs,key)->{
        // Changed from the ccNC theme settings app (set_ui): show the new value here too.
        if("ui-style".equals(key)&&styleSpinner!=null){
            int want="pleos".equals(prefs.getString("ui-style","pleos"))?1:0;
            if(styleSpinner.getSelectedItemPosition()!=want)styleSpinner.setSelection(want);
            if(previewPager!=null)previewPager.setStyle(prefs.getString("ui-style","pleos"));
        }
        if("ui-style".equals(key))syncPaletteOptions();
        if(key!=null&&(key.startsWith("look-")||key.endsWith("-style")||key.startsWith("palette-"))){for(Runnable r:this.lookRefresh)r.run();previewCorner=Looks.pleos(prefs,"split")?24:10;}
        if("ui-mode".equals(key)&&modeSpinner!=null){
            String m=prefs.getString("ui-mode","auto");int want="black".equals(m)?1:"white".equals(m)?2:0;
            if(modeSpinner.getSelectedItemPosition()!=want)modeSpinner.setSelection(want);
        }
        if("order".equals(key)||"enabled".equals(key)){
            rebuildRegistry();render();
        }
        if(MediaOptions.PAGE.equals(key)||"climate-page".equals(key)){
            registry.setEnabled("builtin/media",MediaOptions.page(prefs));
            registry.setEnabled("builtin/climate",prefs.getBoolean("climate-page",false));
            int media=registry.isEnabled("builtin/media")?1:0,climate=registry.isEnabled("builtin/climate")?1:0;
            if(mediaPageOption!=null&&mediaPageOption.getSelectedItemPosition()!=media)mediaPageOption.setSelection(media);
            if(climatePageOption!=null&&climatePageOption.getSelectedItemPosition()!=climate)climatePageOption.setSelection(climate);
            render();
        }
        renderRailItems();refreshPreview();
    };
    private final kr.blackr.split.climate.ClimateCard.Actions previewActions=action->{};

    private void renderRailItems(){
        if(railItems==null)return;
        railItems.removeAllViews();
        boolean custom="custom".equals(preferences.getString("rail-preset","custom"));
        String[] cycles={"열선부터","통풍부터","열선만","통풍만"};
        int cycle=Math.max(0,Math.min(3,RailConfiguration.seatCycle(preferences)));
        if(railCycleButton!=null){railCycleButton.setText("시트 버튼 순서 · "+cycles[cycle]);railCycleButton.setEnabled(custom);}
        if(railCycleHelp!=null){
            String help=cycle==2?"열선만 사용합니다. 꺼진 뒤 다시 누르면 열선이 켜집니다."
                    :cycle==3?"통풍만 사용합니다. 꺼진 뒤 다시 누르면 통풍이 켜집니다."
                    :"꺼진 뒤 3초 안에 다시 누르면 반대 기능이 켜지고, 3초가 지나면 선택한 우선 기능으로 시작합니다.";
            railCycleHelp.setText(help);
        }
        List<String> active=new ArrayList<>(Arrays.asList(RailConfiguration.effective(preferences)));
        int used=RailConfiguration.used(active),capacity=RailConfiguration.capacity(preferences);
        if(!custom)railItems.addView(text("추천 구성은 고정되어 있습니다. 버튼을 추가하려면 ‘내 구성’을 선택하세요.",14,MUTED));
        else if(used>=capacity)railItems.addView(text("사용 가능한 칸이 모두 찼습니다. 버튼을 끄면 다른 버튼을 추가할 수 있습니다.",14,MUTED));
        railItems.addView(text("화면을 위아래로 밀어 모든 버튼을 확인하세요.",14,MUTED));
        LinearLayout groups=new LinearLayout(this);railItems.addView(groups,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout inactive=railColumn(groups,"사용 안 함"),selected=railColumn(groups,"사용 중 · "+used+"/"+capacity+"칸");
        for(String id:RailConfiguration.customOrder(preferences))if(!active.contains(id))railRow(inactive,id,false,custom,active,used,capacity);
        for(String id:active)railRow(selected,id,true,custom,active,used,capacity);
    }
    private LinearLayout railColumn(LinearLayout groups,String title){
        LinearLayout column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);column.setPadding(dp(8),dp(10),dp(8),dp(6));column.setBackground(card(0xff182930));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(4),dp(10),dp(4),0);groups.addView(column,lp);
        column.addView(text(title,15,ACCENT));
        // The outer settings page owns vertical scrolling.  An inner list
        // steals gestures while its bottom is clipped by that page, making
        // some buttons unreachable on the vehicle's short display.
        LinearLayout rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);
        column.addView(rows,new LinearLayout.LayoutParams(-1,-2));return rows;
    }
    private void railRow(LinearLayout group,String id,boolean enabled,boolean custom,List<String> active,int used,int capacity){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);row.setPadding(dp(4),dp(5),dp(4),dp(5));group.addView(row);
        TextView name=text(RailConfiguration.label(id)+(RailConfiguration.cost(id)==2?" · 2칸":""),14,TEXT);row.addView(name);
        LinearLayout actions=new LinearLayout(this);row.addView(actions);int position=active.indexOf(id);
        if(enabled){
            Button up=button("↑"),down=button("↓");actions.addView(up,new LinearLayout.LayoutParams(0,dp(42),1));actions.addView(down,new LinearLayout.LayoutParams(0,dp(42),1));
            up.setEnabled(custom&&position>0);down.setEnabled(custom&&position<active.size()-1);
            up.setOnClickListener(v->moveRailItem(active,position,-1));
            down.setOnClickListener(v->moveRailItem(active,position,1));
        }
        Button toggle=button(enabled?"끄기":"켜기");actions.addView(toggle,new LinearLayout.LayoutParams(0,dp(42),1));
        toggle.setEnabled(custom&&(enabled||used+RailConfiguration.cost(id)<=capacity));
        toggle.setOnClickListener(v->{if(enabled)active.remove(id);else active.add(id);saveRailItems(active,RailConfiguration.customOrder(preferences));});
    }
    private void moveRailItem(List<String> active,int position,int delta){
        List<String> order=RailConfiguration.customOrder(preferences);
        java.util.Collections.swap(order,order.indexOf(active.get(position)),order.indexOf(active.get(position+delta)));
        saveRailItems(active,order);
    }
    private void saveRailItems(List<String> active,List<String> order){
        ArrayList<String> sorted=new ArrayList<>();for(String id:order)if(active.contains(id))sorted.add(id);
        String key=RailConfiguration.key(preferences);
        preferences.edit().putString(key,android.text.TextUtils.join(",",sorted)).putString(key+"-order",android.text.TextUtils.join(",",order)).apply();
    }

    /** Render the same native widget views at the panel's real pixel dimensions. */
    private static final class PreviewFrame extends FrameLayout {
        private float scale=1f,offsetX,offsetY;
        private int contentWidth=644,contentHeight=635;
        PreviewFrame(Activity context){super(context);setClipChildren(true);}
        void setContentSize(int width,int height){contentWidth=width;contentHeight=height;requestLayout();}
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int width=MeasureSpec.getSize(widthSpec),height=MeasureSpec.getSize(heightSpec);
            setMeasuredDimension(width,height);
            for(int i=0;i<getChildCount();i++)getChildAt(i).measure(MeasureSpec.makeMeasureSpec(contentWidth,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(contentHeight,MeasureSpec.EXACTLY));
            scale=Math.min(width/(float)contentWidth,height/(float)contentHeight);offsetX=(width-contentWidth*scale)/2f;offsetY=(height-contentHeight*scale)/2f;
        }
        @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){for(int i=0;i<getChildCount();i++)getChildAt(i).layout(0,0,contentWidth,contentHeight);}
        @Override protected void dispatchDraw(android.graphics.Canvas canvas){int save=canvas.save();canvas.translate(offsetX,offsetY);canvas.scale(scale,scale);super.dispatchDraw(canvas);canvas.restoreToCount(save);}
        @Override public boolean onInterceptTouchEvent(MotionEvent event){return true;}
    }
    private static final class PreviewPanel extends FrameLayout {
        private final boolean rounded;
        private final int color;
        private final android.graphics.Path outline=new android.graphics.Path();
        PreviewPanel(Activity context,boolean rounded,int color){
            super(context);this.rounded=rounded;this.color=color;
            int inset=rounded?12:0;setPadding(inset,inset,inset,inset);
        }
        @Override public void draw(android.graphics.Canvas canvas){
            int save=canvas.save();outline.reset();
            if(rounded&&getWidth()>24&&getHeight()>24)outline.addRoundRect(new android.graphics.RectF(12,12,getWidth()-12,getHeight()-12),previewCorner,previewCorner,android.graphics.Path.Direction.CW);
            else outline.addRect(0,0,getWidth(),getHeight(),android.graphics.Path.Direction.CW);
            canvas.clipPath(outline);canvas.drawColor(color);super.draw(canvas);canvas.restoreToCount(save);
        }
    }

    private void createPreview(LinearLayout columns){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(12),dp(12),dp(12),dp(12));panel.setBackground(card(CARD));
        columns.addView(panel,new LinearLayout.LayoutParams(0,-1,4));
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);panel.addView(header);
        previewHeading=text("미리보기",18,TEXT);previewHeading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);header.addView(previewHeading,new LinearLayout.LayoutParams(0,-2,1));
        previewZoom=button("크게 보기");header.addView(previewZoom,new LinearLayout.LayoutParams(dp(92),dp(38)));previewZoom.setOnClickListener(v->showRailPreview());
        LinearLayout navigation=new LinearLayout(this);previewNavigation=navigation;navigation.setGravity(Gravity.CENTER_VERTICAL);panel.addView(navigation);
        previewPrevious=button("‹");previewNext=button("›");previewTitle=text("",14,TEXT);previewTitle.setGravity(Gravity.CENTER);
        navigation.addView(previewPrevious,new LinearLayout.LayoutParams(dp(48),dp(44)));navigation.addView(previewTitle,new LinearLayout.LayoutParams(0,dp(44),1));navigation.addView(previewNext,new LinearLayout.LayoutParams(dp(48),dp(44)));
        previewPrevious.setOnClickListener(v->{if(previewPager!=null)previewPager.move(-1);});previewNext.setOnClickListener(v->{if(previewPager!=null)previewPager.move(1);});
        previewFrame=new PreviewFrame(this);panel.addView(previewFrame,new LinearLayout.LayoutParams(-1,0,1));
        previewHost=new FrameLayout(this);previewFrame.addView(previewHost);
        previewStatus=text("",13,MUTED);previewStatus.setGravity(Gravity.CENTER);panel.addView(previewStatus);
    }
    private void showRailPreview(){
        if(!preferences.getBoolean("panel-active",false)||!preferences.getBoolean("climate-rail",false))return;
        int railHeight=preferences.getBoolean("rail-covers-footer",true)?720:635;
        PreviewFrame frame=new PreviewFrame(this);frame.setContentSize(kr.blackr.split.climate.ClimateRail.WIDTH,railHeight);
        FrameLayout host=new FrameLayout(this);frame.addView(host);
        kr.blackr.split.climate.ClimateRail bar=new kr.blackr.split.climate.ClimateRail(this,previewActions);
        bar.setPreview(true);bar.setOrder(RailConfiguration.seatCycle(preferences));bar.setItems(RailConfiguration.effective(preferences));
        host.addView(bar,new FrameLayout.LayoutParams(kr.blackr.split.climate.ClimateRail.WIDTH,railHeight,Gravity.CENTER));
        int displayHeight=getResources().getDisplayMetrics().heightPixels;
        LinearLayout container=new LinearLayout(this);container.setPadding(dp(16),0,dp(16),0);
        container.addView(frame,new LinearLayout.LayoutParams(dp(140),Math.max(dp(150),displayHeight-dp(130))));
        new android.app.AlertDialog.Builder(this).setTitle("공조바 미리보기").setView(container).setPositiveButton("닫기",null).show();
    }
    private void previewMessage(String value){previewStatus.setText(value);previewStatus.setVisibility(value.isEmpty()?View.GONE:View.VISIBLE);}

    /** Only settings previews use sample values; the live widget waits for OEM data. */
    private kr.blackr.split.climate.ClimateCard climatePreview(boolean light,int color){
        kr.blackr.split.climate.ClimateCard card=new kr.blackr.split.climate.ClimateCard(this,light,previewActions,color);
        card.setPleos("pleos".equals(preferences.getString("ui-style","pleos")));
        // Both front seats have heat/ventilation; rear seats have two heat levels.
        card.render(new int[]{6,6,0,0,1,0,0,1,2,2,0,0});
        return card;
    }

    private void refreshPreview(){
        if(previewHost==null||registry==null)return;
        if(previewPager!=null)previewSelectedKey=previewPager.selectedKey();
        if(previewPager!=null){previewPager.close();previewPager=null;}
        previewHost.removeAllViews();previewMessage("");
        // 2026-12-17: the preview ignored the style and the screen mode (always the car's day/night and the ccNC palette).
        String screenMode=preferences.getString("ui-mode","auto");
        boolean light="white".equals(screenMode)||(!"black".equals(screenMode)
                &&(getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)!=android.content.res.Configuration.UI_MODE_NIGHT_YES);
        boolean pleosLook="pleos".equals(preferences.getString("ui-style","pleos"));
        int color=pleosLook?(light?0xffffffff:0xff131417):PanelPalette.color(preferences,light);previewHost.setBackgroundColor(Color.TRANSPARENT);
        boolean climate=previewTab==2;
        previewNavigation.setVisibility(climate?View.GONE:View.VISIBLE);
        previewHeading.setText(climate?"공조바 미리보기":"미리보기");
        previewZoom.setVisibility(climate?View.VISIBLE:View.GONE);
        previewZoom.setEnabled(climate&&preferences.getBoolean("panel-active",false)&&preferences.getBoolean("climate-rail",false));
        int railHeight=preferences.getBoolean("rail-covers-footer",true)?720:635;
        boolean themeBar=MediaOptions.keepBar(preferences)
                && splitbar.ThemeModStatusReader.read()==splitbar.ThemeModStatusReader.State.ENABLED;
        int panelHeight=themeBar?635:720;
        previewFrame.setContentSize(climate?kr.blackr.split.climate.ClimateRail.WIDTH:644,climate?railHeight:panelHeight);
        if(previewTab==0&&previewClimateMode!=null){
            previewTitle.setText("열선 / 통풍");previewPrevious.setVisibility(View.INVISIBLE);previewNext.setVisibility(View.INVISIBLE);
            if("stock".equals(previewClimateMode)){previewMessage("순정 화면");return;}
            if("split".equals(previewClimateMode)&&!preferences.getBoolean("panel-active",false)){previewMessage("커스텀 분할화면 사용 안 함");return;}
            previewHost.addView(climatePreview(light,color),new FrameLayout.LayoutParams(-1,-1));return;
        }
        previewPrevious.setVisibility(climate?View.INVISIBLE:View.VISIBLE);previewNext.setVisibility(climate?View.INVISIBLE:View.VISIBLE);
        if(!preferences.getBoolean("panel-active",false)){
            previewTitle.setText(climate?"공조바":"위젯");previewMessage("커스텀 분할화면 사용 안 함");
            previewPrevious.setEnabled(false);previewNext.setEnabled(false);return;
        }
        if(climate){
            previewTitle.setText("공조바");
            if(!preferences.getBoolean("climate-rail",false)){previewMessage("공조바 사용 안 함");return;}
            kr.blackr.split.climate.ClimateRail bar=new kr.blackr.split.climate.ClimateRail(this,previewActions);
            bar.setPreview(true);bar.setOrder(RailConfiguration.seatCycle(preferences));bar.setItems(RailConfiguration.effective(preferences));
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(kr.blackr.split.climate.ClimateRail.WIDTH,railHeight,Gravity.RIGHT|Gravity.TOP);previewHost.addView(bar,lp);return;
        }
        FrameLayout pageHost=new PreviewPanel(this,preferences.getBoolean("rounded-panel",true),color);
        FrameLayout.LayoutParams pageParams=new FrameLayout.LayoutParams(-1,-1);
        if(previewTab==0&&preferences.getBoolean("climate-rail",false))pageParams.rightMargin=kr.blackr.split.climate.ClimateRail.WIDTH;
        previewHost.addView(pageHost,pageParams);
        if(pageParams.rightMargin>0){
            kr.blackr.split.climate.ClimateRail bar=new kr.blackr.split.climate.ClimateRail(this,previewActions);
            bar.setPreview(true);bar.setOrder(RailConfiguration.seatCycle(preferences));bar.setItems(RailConfiguration.effective(preferences));
            previewHost.addView(bar,new FrameLayout.LayoutParams(kr.blackr.split.climate.ClimateRail.WIDTH,-1,Gravity.RIGHT));
        }
        previewPager=new AddonPager(this,pageHost,new AddonPager.Listener(){
            public void onPage(int current,int count,String title){if(previewPager!=null)previewSelectedKey=previewPager.selectedKey();previewTitle.setText(title.isEmpty()?"위젯":title);previewPrevious.setEnabled(current>1);previewNext.setEnabled(current<count);}
            public void onStatus(String message){previewMessage(message);}
        });
        previewPager.setLightTheme(light);previewPager.setPanelColor(color);previewPager.setStyle(preferences.getString("ui-style","pleos"));
        List<AddonDiscovery.Addon> found=AddonDiscovery.find(this),enabled=new ArrayList<>();
        for(WidgetRegistry.Widget widget:registry.all())if(registry.isEnabled(widget.id))for(AddonDiscovery.Addon addon:found)if(addon.key().equals(widget.id))enabled.add(addon);
        if(MediaOptions.page(preferences)){kr.blackr.split.media.MediaCard media=new kr.blackr.split.media.MediaCard(this,light,color);media.setTag("media");media.setSourceMode(0,true);previewPager.addExtraPage(media,"미디어");}
        if(preferences.getBoolean("climate-page",false)){kr.blackr.split.climate.ClimateCard card=climatePreview(light,color);card.setTag("climate");previewPager.addExtraPage(card,"열선 / 통풍");}
        previewPager.setPagesWithOrder(enabled,registry.savedOrder());previewPager.restoreSelection(previewSelectedKey);previewPager.setVisible(true);
    }
    @Override protected void onPause(){if(previewPager!=null)previewPager.setVisible(false);super.onPause();}
    @Override protected void onResume(){super.onResume();if(previewPager!=null)previewPager.setVisible(true);}
    @Override protected void onDestroy(){preferences.unregisterOnSharedPreferenceChangeListener(preferenceListener);if(previewPager!=null)previewPager.close();super.onDestroy();}
    @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);if(tabBar!=null)for(int i=0;i<tabBar.getChildCount();i++)if(tabBar.getChildAt(i).isSelected())state.putInt("tab5",i);}
    /** 2026-12-17: Pleos paints its own white / black panel, so the background colours only apply to the ccNC style. */
    private final List<Button> paletteButtons=new ArrayList<Button>();
    private TextView paletteHint;
    // ---- looks (스타일 tab) and the bar tab ----
    private static final android.net.Uri THEME=android.net.Uri.parse("content://dev.neev.ccnc.settings");
    private static final String[] LOOK_VALUES={"ccnc","5w","pleos","custom","linked"},LOOK_NAMES={"ccNC","5W","Pleos","유저 커스텀","하단바와 연동"};
    private static final String PLEOS_LIGHT="#FFFFFF",PLEOS_DARK="#131417";
    private final ArrayList<Runnable> lookRefresh=new ArrayList<Runnable>();
    private LinearLayout barBox;
    private Bundle themeValues(){
        try{return getPackageManager().resolveContentProvider(THEME.getAuthority(),0)==null?null:getContentResolver().call(THEME,"get",null,null);}
        catch(RuntimeException unavailable){return null;}
    }
    private boolean themeSet(String key,String value){
        try{Bundle b=new Bundle();b.putString("key",key);b.putString("value",value);getContentResolver().call(THEME,"set",null,b);return true;}
        catch(RuntimeException unavailable){android.widget.Toast.makeText(this,"하단바 설정을 저장하지 못했어요.",android.widget.Toast.LENGTH_LONG).show();return false;}
    }
    /** The bar draws from the theme's own palette values: keep this app's copy of the bar look in step with them. */
    private void syncBarLook(){
        Bundle theme=themeValues();if(theme==null)return;
        String l=theme.getString("palette-light","ccnc"),d=theme.getString("palette-dark","ccnc");
        String look="ccnc".equals(l)&&"ccnc".equals(d)?"ccnc":"5w".equals(l)&&"5w".equals(d)?"5w":PLEOS_LIGHT.equalsIgnoreCase(l)&&PLEOS_DARK.equalsIgnoreCase(d)?"pleos":"custom";
        boolean hex="custom".equals(look)&&l.matches("#[0-9a-fA-F]{6}");
        if(look.equals(Looks.get(preferences,"bar"))&&(!hex||Color.parseColor(l)==Looks.rgb(preferences,"bar")))return;
        SharedPreferences.Editor e=preferences.edit();Looks.store(preferences,e,"bar",look,hex?Color.parseColor(l):0,hex);e.apply();
    }
    private void applyLook(String element,String value,int rgb,boolean hasRgb){
        if("bar".equals(element)){
            String hex=String.format(java.util.Locale.ROOT,"#%06X",rgb&0xffffff);
            String l="pleos".equals(value)?PLEOS_LIGHT:"custom".equals(value)?hex:value,d="pleos".equals(value)?PLEOS_DARK:"custom".equals(value)?hex:value;
            if(!themeSet("palette-light",l)||!themeSet("palette-dark",d))return;
        }
        android.util.Log.i("CustomSplitUi","settings look "+element+"="+value);
        SharedPreferences.Editor e=preferences.edit();Looks.store(preferences,e,element,value,rgb,hasRgb);e.apply();
        getContentResolver().notifyChange(PanelConfigProvider.URI,null);
        for(Runnable r:lookRefresh)r.run();
        if("bar".equals(element))barOptions();
        previewCorner=Looks.pleos(preferences,"split")?24:10;
        if(previewPager!=null)previewPager.setStyle(preferences.getString("ui-style","pleos"));
    }
    private void lookOption(LinearLayout parent,final String label,final String element){
        final boolean bar="bar".equals(element);
        final Button select=button("");
        final Runnable refresh=new Runnable(){public void run(){
            String value=Looks.get(preferences,element);int i=Math.max(0,Arrays.asList(LOOK_VALUES).indexOf(value));
            select.setText(LOOK_NAMES[i]+("custom".equals(value)?String.format(java.util.Locale.ROOT," · #%06X",Looks.rgb(preferences,element)&0xffffff):""));
        }};
        refresh.run();lookRefresh.add(refresh);
        select.setOnClickListener(v->{
            // Bar: no "linked". Voice recognition and app drawer: ccNC or Pleos only (the user 2026-12-18).
            final boolean two="voice".equals(element)||"drawer".equals(element);
            final String[] values=two?new String[]{"ccnc","pleos"}:bar?Arrays.copyOf(LOOK_VALUES,4):LOOK_VALUES;
            final String[] names=new String[values.length];
            for(int i=0;i<values.length;i++)names[i]=LOOK_NAMES[Arrays.asList(LOOK_VALUES).indexOf(values[i])];
            chooser(label,names,Arrays.asList(values).indexOf(Looks.get(preferences,element)),which->{
                if(!"custom".equals(values[which])){applyLook(element,values[which],0,false);return;}
                colorDialog(label+" · 유저 커스텀 색상",Looks.rgb(preferences,element),rgb->applyLook(element,"custom",rgb,true));
            });
        });
        row(parent,label,select);
    }
    // Own callback types: java.util.function is not on the car (Android 4.4).
    private interface IndexPick { void pick(int index); }
    private interface AppPick { void pick(String component); }
    /**
     * Custom colour: a sample and one slider each for red, green and blue (0-255), on this screen's own dark panel.
     * "적용" hands over the opaque colour; "취소" changes nothing.
     */
    private void colorDialog(String title,int initial,final IndexPick result){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(22),dp(16),dp(22),dp(14));box.setBackground(card(CARD));
        TextView heading=text(title,18,TEXT);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);box.addView(heading);
        final TextView sample=text("",18,TEXT);sample.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sampleParams=new LinearLayout.LayoutParams(-1,dp(56));sampleParams.topMargin=dp(10);box.addView(sample,sampleParams);
        final int[] channels={Color.red(initial),Color.green(initial),Color.blue(initial)};
        final TextView[] labels=new TextView[3];final String[] names={"빨강","초록","파랑"};
        final Runnable refresh=new Runnable(){public void run(){
            int rgb=Color.rgb(channels[0],channels[1],channels[2]);
            GradientDrawable fill=card(rgb);fill.setStroke(dp(1),0x66ffffff);sample.setBackground(fill);
            sample.setText(String.format(java.util.Locale.ROOT,"#%06X",rgb&0xffffff));
            sample.setTextColor(kr.blackr.split.bar.RouteButtonPalette.ink(rgb));
            for(int i=0;i<3;i++)labels[i].setText(names[i]+"  "+channels[i]);
        }};
        for(int i=0;i<3;i++){
            final int channel=i;
            labels[i]=text("",15,TEXT);LinearLayout.LayoutParams labelParams=new LinearLayout.LayoutParams(-1,-2);labelParams.topMargin=dp(10);box.addView(labels[i],labelParams);
            android.widget.SeekBar slider=new android.widget.SeekBar(this);slider.setContentDescription(names[i]);slider.setMax(255);slider.setProgress(channels[i]);
            box.addView(slider,new LinearLayout.LayoutParams(-1,dp(44)));
            slider.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(android.widget.SeekBar b,int value,boolean user){channels[channel]=value;refresh.run();}
                public void onStartTrackingTouch(android.widget.SeekBar b){} public void onStopTrackingTouch(android.widget.SeekBar b){}
            });
        }
        refresh.run();
        final android.app.Dialog dialog=new android.app.Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout buttons=new LinearLayout(this);buttons.setOrientation(LinearLayout.HORIZONTAL);
        Button cancel=button("취소");cancel.setOnClickListener(v->dialog.dismiss());
        Button ok=button("적용");ok.setOnClickListener(v->{dialog.dismiss();result.pick(Color.rgb(channels[0],channels[1],channels[2]));});
        LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,dp(48),1);left.rightMargin=dp(10);buttons.addView(cancel,left);
        buttons.addView(ok,new LinearLayout.LayoutParams(0,dp(48),1));
        LinearLayout.LayoutParams buttonParams=new LinearLayout.LayoutParams(-1,-2);buttonParams.topMargin=dp(12);box.addView(buttons,buttonParams);
        dialog.setContentView(box,new android.view.ViewGroup.LayoutParams(dp(600),-2));
        if(dialog.getWindow()!=null)dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
        dialog.show();
    }
    private boolean barPreviewLight;private boolean barPreviewModeSet;
    /**
     * A list to choose from. The car's stock list dialog showed the items in near-white on a white panel
     * (car capture 2026-12-18), so the list is this screen's own dark panel with one button per item; the
     * current one is marked. Touching an item applies it at once; "닫기" leaves it as it is.
     */
    private void chooser(String title,String[] names,int current,final IndexPick pick){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(18),dp(14),dp(18),dp(12));box.setBackground(card(CARD));
        TextView heading=text(title,18,TEXT);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);box.addView(heading);
        LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll=new ScrollView(this);scroll.addView(list);
        LinearLayout.LayoutParams listParams=new LinearLayout.LayoutParams(-1,0,1);listParams.topMargin=dp(8);box.addView(scroll,listParams);
        final android.app.Dialog dialog=new android.app.Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        for(int i=0;i<names.length;i++){
            final int index=i;
            TextView item=text((i==current?"●  ":"     ")+names[i],17,i==current?ACCENT:TEXT);
            item.setGravity(Gravity.CENTER_VERTICAL);item.setPadding(dp(14),0,dp(14),0);item.setBackground(card(BG));item.setClickable(true);
            item.setOnClickListener(v->{dialog.dismiss();pick.pick(index);});
            LinearLayout.LayoutParams itemParams=new LinearLayout.LayoutParams(-1,dp(52));itemParams.topMargin=dp(6);list.addView(item,itemParams);
        }
        Button close=button("닫기");close.setOnClickListener(v->dialog.dismiss());
        LinearLayout.LayoutParams closeParams=new LinearLayout.LayoutParams(-1,dp(48));closeParams.topMargin=dp(10);box.addView(close,closeParams);
        dialog.setContentView(box,new android.view.ViewGroup.LayoutParams(dp(560),Math.min(dp(430),dp(150)+names.length*dp(58))));
        if(dialog.getWindow()!=null)dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
        dialog.show();
    }
    private void themeChoice(LinearLayout parent,final String label,final String[] names,final String current,final IndexPick pick){
        final Button select=button(current);
        select.setOnClickListener(v->chooser(label,names,Arrays.asList(names).indexOf(current),pick));
        row(parent,label,select);
    }
    private void pickThemeApp(final String title,final AppPick done){
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        final List<android.content.pm.ResolveInfo> apps=getPackageManager().queryIntentActivities(query,0);
        java.util.Collections.sort(apps,new android.content.pm.ResolveInfo.DisplayNameComparator(getPackageManager()));
        String[] labels=new String[apps.size()];for(int i=0;i<labels.length;i++)labels[i]=apps.get(i).loadLabel(getPackageManager()).toString();
        chooser(title,labels,-1,which->{
            android.content.pm.ResolveInfo app=apps.get(which);
            done.pick(new android.content.ComponentName(app.activityInfo.packageName,app.activityInfo.name).flattenToString());
        });
    }
    private String appLabel(String component){
        try{android.content.ComponentName c=android.content.ComponentName.unflattenFromString(component);
            return c==null?component:getPackageManager().getActivityInfo(c,0).loadLabel(getPackageManager()).toString();}
        catch(android.content.pm.PackageManager.NameNotFoundException gone){return component;}
    }
    /** 하단바 tab. The values live in the theme settings app; that app has no icon of its own any more. */
    private void barOptions(){
        if(barBox==null)return;
        barBox.removeAllViews();
        final Bundle theme=themeValues();
        if(theme==null){barBox.addView(text("하단바 설정을 불러오지 못했어요.",14,MUTED));return;}
        // Bar preview (the old theme settings screen had it): the bar as the car draws it, for the mode shown on its button.
        if(!barPreviewModeSet){barPreviewLight=(getResources().getConfiguration().uiMode&48)==16;barPreviewModeSet=true;}
        section(barBox,"하단바 미리보기");
        Button previewMode=button((barPreviewLight?"화이트":"블랙")+" 모드 미리보기");
        previewMode.setOnClickListener(v->{barPreviewLight=!barPreviewLight;barOptions();});
        barBox.addView(previewMode);
        kr.blackr.split.bar.BarPreview barPreview=new kr.blackr.split.bar.BarPreview(this);
        barPreview.setContentDescription("하단바 미리보기");
        int previewProgress;try{previewProgress=Color.parseColor(theme.getString("progress-color","#F7B563"));}catch(RuntimeException bad){previewProgress=0xfff7b563;}
        barPreview.setTheme(barPreviewLight,theme.getString(barPreviewLight?"palette-light":"palette-dark","ccnc"),previewProgress);
        final boolean previewRight="RIGHT".equals(theme.getString("route_button_style","STOCK"));
        final String previewTarget=theme.getString("route_button_target","Apps");
        android.graphics.drawable.Drawable previewIcon=null;
        if(previewRight&&!Arrays.asList("Apps","설정","미디어 재생·일시정지").contains(previewTarget))try{
            android.content.ComponentName component=android.content.ComponentName.unflattenFromString(previewTarget);
            previewIcon=component==null?getPackageManager().getApplicationIcon(previewTarget):getPackageManager().getActivityIcon(component);
        }catch(android.content.pm.PackageManager.NameNotFoundException gone){}
        barPreview.setShortcut(previewRight,previewTarget,previewIcon);
        LinearLayout.LayoutParams previewParams=new LinearLayout.LayoutParams(-1,-2);previewParams.topMargin=dp(6);previewParams.bottomMargin=dp(6);
        barBox.addView(barPreview,previewParams);
        section(barBox,"하단바");
        // First colour: the stock ccNC playback line (owner's manual picture, 2026-12-18); it replaced the old sand #FFD99C.
        final String[] colors={"#F7B563","#72D5F5","#82C0DF","#B79AF4","#F39DAD","#FFFFFF"},colorNames={"순정","스카이","민트","라벤더","로즈","화이트"};
        int color=Math.max(0,Arrays.asList(colors).indexOf(theme.getString("progress-color",colors[0])));
        themeChoice(barBox,"재생바 색상",colorNames,colorNames[color],i->{if(themeSet("progress-color",colors[i]))barOptions();});
        final boolean right="RIGHT".equals(theme.getString("route_button_style","STOCK"));
        // Apps is the way to NEMESIS: a change that leaves neither the swipe nor the round button on Apps gets a warning first.
        final boolean swipeApps="apps".equals(theme.getString("mode","apps")),buttonApps="Apps".equals(theme.getString("route_button_target","Apps"));
        final boolean hasApps=swipeApps||(right&&buttonApps);
        themeChoice(barBox,"우측 원형 버튼",new String[]{"끄기","켜기"},right?"켜기":"끄기",i->appsGuard(hasApps&&!swipeApps&&!(i==1&&buttonApps),()->{if(themeSet("route_button_style",i==1?"RIGHT":"STOCK"))barOptions();}));
        if(right){
            final String[] targets={"Apps","설정","미디어 재생·일시정지"},targetNames={"Apps","Setting","미디어 재생/일시정지","선택 App 바로가기"};
            String target=theme.getString("route_button_target","Apps");int t=Arrays.asList(targets).indexOf(target);
            themeChoice(barBox,"버튼 동작",targetNames,t<0?appLabel(target):targetNames[t],i->appsGuard(hasApps&&!swipeApps&&i!=0,()->{
                if(i==3)pickThemeApp("선택 App 바로가기",component->{if(themeSet("route_button_target",component))barOptions();});
                else if(themeSet("route_button_target",targets[i]))barOptions();
            }));
        }
        section(barBox,"하단 중앙 스와이프");
        final String[] actions={"none","apps","favorite","control","warm"},actionNames={"사용 안 함","Apps","특정 앱","미디어 재생·일시정지","열선 / 통풍"};
        int action=Math.max(0,Arrays.asList(actions).indexOf(theme.getString("mode","apps")));
        String favorite=theme.getString("favorite","");
        themeChoice(barBox,"아래에서 위로 밀기",actionNames,action==2&&!favorite.isEmpty()?"특정 앱 · "+appLabel(favorite):actionNames[action],i->appsGuard(hasApps&&i!=1&&!(right&&buttonApps),()->{
            if(i==2)pickThemeApp("특정 앱",component->{if(themeSet("favorite",component)&&themeSet("mode","favorite"))barOptions();});
            else if(themeSet("mode",actions[i]))barOptions();
        }));
    }
    /** Runs the change at once, or after the driver confirms the warning when it removes the last way into Apps. */
    private void appsGuard(boolean losesApps,final Runnable change){
        if(!losesApps){change.run();return;}
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(22),dp(18),dp(22),dp(14));box.setBackground(card(CARD));
        TextView heading=text("Apps로 들어가는 방법이 없어집니다",19,TEXT);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);box.addView(heading);
        TextView body=text("Apps가 없으면 NEMESIS에 진입할 수 없습니다.\n이후에는 홈 화면 우측 하단의 미디어 영역을 길게 눌러 테마 설정에 들어갈 수 있습니다.",16,TEXT);
        LinearLayout.LayoutParams bodyParams=new LinearLayout.LayoutParams(-1,0,1);bodyParams.topMargin=dp(12);box.addView(body,bodyParams);
        final android.app.Dialog dialog=new android.app.Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout buttons=new LinearLayout(this);buttons.setOrientation(LinearLayout.HORIZONTAL);
        Button cancel=button("취소");cancel.setOnClickListener(v->dialog.dismiss());
        Button ok=button("변경");ok.setOnClickListener(v->{dialog.dismiss();change.run();});
        LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,dp(48),1);left.rightMargin=dp(10);buttons.addView(cancel,left);
        buttons.addView(ok,new LinearLayout.LayoutParams(0,dp(48),1));
        LinearLayout.LayoutParams buttonParams=new LinearLayout.LayoutParams(-1,-2);buttonParams.topMargin=dp(12);box.addView(buttons,buttonParams);
        dialog.setContentView(box,new android.view.ViewGroup.LayoutParams(dp(600),dp(250)));
        if(dialog.getWindow()!=null)dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
        dialog.show();
    }
    private void syncPaletteOptions(){
        boolean pleos="pleos".equals(preferences.getString("ui-style","pleos"));
        for(Button b:paletteButtons){b.setEnabled(!pleos);b.setAlpha(pleos?.45f:1f);}
        if(paletteHint!=null)paletteHint.setVisibility(pleos?View.VISIBLE:View.GONE);
    }
    private void paletteOption(LinearLayout parent,boolean light){
        String key=PanelPalette.key(light),caption=(light?"화이트":"블랙")+" 모드 배경";
        Button select=button(caption+" · "+PanelPalette.NAMES[preferences.getInt(key,0)]);
        parent.addView(select);paletteButtons.add(select);
        select.setOnClickListener(v->{
            boolean installed=PanelPalette.installed();
            LinearLayout choices=new LinearLayout(this);
            choices.setOrientation(LinearLayout.VERTICAL);
            android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle(caption).setView(choices).create();
            for(int i=0;i<PanelPalette.NAMES.length;i++){
                final int choice=i;
                Button item=button(PanelPalette.NAMES[i]);choices.addView(item);
                item.setEnabled(choice!=3||installed);
                item.setOnClickListener(view->{
                    dialog.dismiss();
                    if(choice==2){
                        colorDialog(caption+" · 유저 커스텀 색상",preferences.getInt(key+"-rgb",PanelPalette.color(preferences,light)),rgb->{
                            preferences.edit().putInt(key+"-rgb",rgb|0xff000000).putInt(key,choice).apply();
                            select.setText(caption+" · "+PanelPalette.NAMES[choice]);
                        });
                    }else{
                        preferences.edit().putInt(key,choice).apply();
                        select.setText(caption+" · "+PanelPalette.NAMES[choice]);
                    }
                });
            }
            dialog.show();
        });
    }
    private LinearLayout widgetColumn(LinearLayout groups,String heading,final boolean enabled){LinearLayout column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);column.setPadding(dp(8),dp(10),dp(8),dp(6));GradientDrawable box=card(enabled?0xff1c3739:0xff182930);box.setStroke(dp(1),enabled?0xff486370:0xff40545b);column.setBackground(box);LinearLayout.LayoutParams columnParams=new LinearLayout.LayoutParams(0,-1,1);columnParams.setMargins(dp(4),dp(10),dp(4),0);groups.addView(column,columnParams);column.addView(text(heading,15,ACCENT));ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);rows.setMinimumHeight(dp(200));scroll.addView(rows);column.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));rows.setOnDragListener(new View.OnDragListener(){public boolean onDrag(View v,DragEvent event){switch(event.getAction()){case DragEvent.ACTION_DRAG_STARTED:return event.getLocalState() instanceof String;case DragEvent.ACTION_DROP:if(!(event.getLocalState() instanceof String))return false;String id=(String)event.getLocalState();if(!enabled&&BuiltinDefaults.CLOCK.equals(id))return false;LinearLayout target=(LinearLayout)v;int position=target.getChildCount();for(int i=0;i<target.getChildCount();i++){View child=target.getChildAt(i);if(event.getY()<child.getTop()+child.getHeight()/2f){position=i;break;}}try{int oldGroupIndex=0;boolean inSame=registry.isEnabled(id)==enabled;for(int i=0;inSame&&i<target.getChildCount();i++){Object tag=target.getChildAt(i).getTag();if(id.equals(tag)){oldGroupIndex=i;break;}}if(inSame&&oldGroupIndex<position)position--;registry.moveToGroup(id,enabled,Math.max(0,position));save();render();return true;}catch(IllegalArgumentException ignored){return false;}default:return true;}}});return rows;}
    private void render(){
        disabledItems.removeAllViews();enabledItems.removeAllViews();final List<WidgetRegistry.Widget> all=registry.all();
        if(all.isEmpty()){TextView empty=text("설치된 위젯이 없습니다",16,MUTED);empty.setGravity(Gravity.CENTER);disabledItems.addView(empty,new LinearLayout.LayoutParams(-1,dp(90)));return;}
        for(int i=0;i<all.size();i++){
            final WidgetRegistry.Widget widget=all.get(i);final boolean enabled=registry.isEnabled(widget.id);final LinearLayout row=new LinearLayout(this);row.setTag(widget.id);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(3),0,dp(3));
            View grip=new View(this){
                private final android.graphics.Paint ink=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                @Override protected void onDraw(android.graphics.Canvas canvas){
                    ink.setColor(MUTED);ink.setStrokeWidth(dp(2));ink.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                    float x=getWidth()/2f,y=getHeight()/2f;
                    for(int line=-1;line<=1;line++)canvas.drawLine(x-dp(7),y+line*dp(5),x+dp(7),y+line*dp(5),ink);
                }
            };
            grip.setContentDescription(widget.title+" 순서 이동");row.addView(grip,new LinearLayout.LayoutParams(dp(36),dp(52)));
            TextView name=text(widget.title,16,TEXT);row.addView(name,new LinearLayout.LayoutParams(0,dp(52),1));name.setGravity(Gravity.CENTER_VERTICAL);View.OnLongClickListener drag=new View.OnLongClickListener(){public boolean onLongClick(View v){return v.startDrag(ClipData.newPlainText("widget",widget.id),new View.DragShadowBuilder(row),widget.id,0);}};
            grip.setOnLongClickListener(drag);name.setOnLongClickListener(drag);
            boolean required=BuiltinDefaults.CLOCK.equals(widget.id);Button toggle=button(required?"필수":enabled?"끄기":"켜기");toggle.setEnabled(!required);row.addView(toggle,new LinearLayout.LayoutParams(dp(58),dp(48)));toggle.setOnClickListener(new View.OnClickListener(){public void onClick(View v){registry.moveToGroup(widget.id,!enabled,Integer.MAX_VALUE);save();render();}});(enabled?enabledItems:disabledItems).addView(row);
        }
    }
    private void save(){
        synchronized(preferences){
            List<String> selectedOrder=new ArrayList<String>(registry.savedOrder());Set<String> selectedEnabled=new HashSet<String>(registry.savedEnabled());
            StringBuilder order=new StringBuilder();for(String id:selectedOrder){if(order.length()>0)order.append(',');order.append(id);}
            preferences.edit().putString("order",order.toString()).putStringSet("enabled",new HashSet<String>(selectedEnabled))
                    .putBoolean(MediaOptions.PAGE,registry.isEnabled("builtin/media")).putBoolean("climate-page",registry.isEnabled("builtin/climate")).apply();
        }
    }
}
