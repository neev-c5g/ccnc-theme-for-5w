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
    private static final int BG=0xff121f28, CARD=0xff20323a, TEXT=0xffeff7f7, MUTED=0xffa9bec1, ACCENT=0xff77decc;
    private SharedPreferences preferences;private WidgetRegistry registry;private LinearLayout disabledItems,enabledItems;
    private android.widget.Spinner mediaPageOption,climatePageOption;
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private GradientDrawable card(int color){GradientDrawable shape=new GradientDrawable();shape.setColor(color);shape.setCornerRadius(dp(12));return shape;}
    private TextView text(String value,int sp,int color){TextView view=new TextView(this);view.setText(value);view.setTextSize(sp);view.setTextColor(color);return view;}
    private Button button(String label){Button b=new Button(this);b.setText(label);b.setTextSize(15);b.setAllCaps(false);return b;}
    private android.widget.Spinner binaryOption(LinearLayout parent, String label, String off, String on,
                              final String key, boolean enabled) {
        parent.addView(text(label, 14, MUTED));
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
        parent.addView(spinner, new LinearLayout.LayoutParams(-1, dp(48)));
        return spinner;
    }
    /** App drawer and voice recognition each have their own ccNC/Pleos look (사용자 2026-12-16; keys shared with the theme). */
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
    /** ccNC or Pleos look of the split widget and banners (사용자 2026-12-16). */
    private void styleOption(LinearLayout parent){
        boolean pleos="pleos".equals(preferences.getString("ui-style","pleos"));previewCorner=pleos?24:10;
        android.widget.Spinner spinner=binaryOption(parent,"스타일","ccNC","Pleos","ui-style-pleos",pleos);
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
        parent.addView(text("화면 모드",14,MUTED));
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
        parent.addView(spinner,new LinearLayout.LayoutParams(-1,dp(48)));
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
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(24),dp(14),dp(24),dp(14));page.setBackgroundColor(BG);
        TextView heading=text("분할화면 커스텀",25,TEXT);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);page.addView(heading);
        TextView subtitle=text("오른쪽 분할화면과 위젯을 설정합니다",13,MUTED);page.addView(subtitle);
        LinearLayout columns=new LinearLayout(this);columns.setOrientation(LinearLayout.HORIZONTAL);LinearLayout.LayoutParams body=new LinearLayout.LayoutParams(-1,0,1);body.topMargin=dp(12);page.addView(columns,body);
        LinearLayout options=new LinearLayout(this);options.setOrientation(LinearLayout.VERTICAL);options.setPadding(dp(16),dp(12),dp(16),dp(12));options.setBackground(card(CARD));LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,-1,6);left.rightMargin=dp(14);ScrollView optionsScroll=new ScrollView(this);optionsScroll.addView(options);columns.addView(optionsScroll,left);
        TextView settingsTitle=text("화면 설정",18,TEXT);settingsTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);options.addView(settingsTitle);
        android.widget.Switch active=new android.widget.Switch(this);active.setText("커스텀 분할화면 사용");active.setTextColor(TEXT);active.setTextSize(16);active.setChecked(preferences.getBoolean("panel-active",false));active.setOnClickListener(new View.OnClickListener(){public void onClick(View v){preferences.edit().putBoolean("panel-active",active.isChecked()).apply();}});page.addView(active,1);
        binaryOption(options,"둥근 모서리","끄기","켜기","rounded-panel",preferences.getBoolean("rounded-panel",true));
        CheckBox stockToggle=new CheckBox(this);stockToggle.setText("순정 화면 전환 버튼 표시");stockToggle.setTextColor(TEXT);stockToggle.setTextSize(16);stockToggle.setChecked(preferences.getBoolean("show-stock-button",true));stockToggle.setOnClickListener(new View.OnClickListener(){public void onClick(View v){preferences.edit().putBoolean("show-stock-button",((CheckBox)v).isChecked()).apply();}});options.addView(stockToggle);
        TextView themeLabel=text("패널 테마: 차량 화면 모드에 따라 자동 변경",14,MUTED);options.addView(themeLabel);
        mediaPageOption=binaryOption(options, "미디어 표시", "사용 안 함", "사용", MediaOptions.PAGE, MediaOptions.page(preferences));
        climatePageOption=binaryOption(options, "열선 / 통풍 위젯", "사용 안 함", "사용", "climate-page", preferences.getBoolean("climate-page",false));
        paletteOption(options,true);
        paletteOption(options,false);
        TextView noticeTitle=text("순정 알림 팝업",18,TEXT);noticeTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);noticeTitle.setPadding(0,dp(14),0,0);options.addView(noticeTitle);
        options.addView(text("분할 패널을 선택하면 순정 팝업 대신 오른쪽 카드로 표시합니다. 카드를 띄우지 못하면 순정 팝업이 그대로 나옵니다.",13,MUTED));
        binaryOption(options,"카플레이 알림","순정","분할 패널","notice-carplay",preferences.getBoolean("notice-carplay",true));
        binaryOption(options,"지능형 공기 순환 알림","순정","분할 패널","notice-smartvent",preferences.getBoolean("notice-smartvent",true));
        binaryOption(options,"운전자 위치 기억 알림","순정","분할 패널","notice-ims",preferences.getBoolean("notice-ims",true));
        binaryOption(options,"빌트인 캠 알림","순정","분할 패널","notice-builtincam",preferences.getBoolean("notice-builtincam",true));
        binaryOption(options,"음성인식 안내 알림","순정","분할 패널","notice-voice",preferences.getBoolean("notice-voice",true));
        binaryOption(options,"블루투스 연결·해제 알림","순정","분할 패널","notice-bluetooth",preferences.getBoolean("notice-bluetooth",true));
        binaryOption(options,"전화 안내 알림","순정","분할 패널","notice-phone",preferences.getBoolean("notice-phone",true));
        binaryOption(options,"카플레이 연결 시 화면","그대로 두기","카플레이로 이동","carplay-auto-open",preferences.getBoolean("carplay-auto-open",false));
        binaryOption(options,"카플레이 화면 위 분할 패널","끄기","오른쪽 손잡이로 열기","carplay-overlay",preferences.getBoolean("carplay-overlay",true));
        binaryOption(options,"전화 수신","분할 화면 전체","위쪽 배너 (받기·끊기)","call-banner",preferences.getBoolean("call-banner",true));
        styleOption(options);
        partStyleOption(options,"앱 서랍 스타일",PanelConfigProvider.DRAWER_STYLE);
        partStyleOption(options,"음성인식 스타일",PanelConfigProvider.VOICE_STYLE);
        modeOption(options);
        binaryOption(options,"음성인식 화면","순정","스타일에 맞춤","voice-skin",preferences.getBoolean("voice-skin",true));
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
        cycleButton.setOnClickListener(v->new android.app.AlertDialog.Builder(this).setTitle("시트 버튼 순서")
            .setSingleChoiceItems(cycles,preferences.getInt("seat-cycle",0),(dialog,index)->{
                preferences.edit().putInt("seat-cycle",index).apply();cycleButton.setText("시트 버튼 순서 · "+cycles[index]);dialog.dismiss();
            }).show());
        railCycleHelp=text("",14,MUTED);railOptions.addView(railCycleHelp);
        binaryOption(railOptions, "공조바로 하단바 덮기", "NO", "YES", "rail-covers-footer", preferences.getBoolean("rail-covers-footer",true));
        railOptions.addView(text("운전석과 조수석은 각각 2칸, 나머지 버튼은 1칸을 사용합니다.",14,MUTED));
        railItems=new LinearLayout(this);railItems.setOrientation(LinearLayout.VERTICAL);railOptions.addView(railItems);
        options.addView(text("열선 / 통풍 버튼 표시",14,MUTED));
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
        options.addView(climateMode,new LinearLayout.LayoutParams(-1,dp(48)));
        binaryOption(options, "하단바", "가리기", "가리지 않기", MediaOptions.KEEP_BAR, MediaOptions.keepBar(preferences));
        TextView clockLabel=text("시계 표시",14,MUTED);options.addView(clockLabel);final android.widget.Spinner clock=new android.widget.Spinner(this);android.widget.ArrayAdapter<String> clockAdapter=new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,new String[]{"아날로그","디지털"});clockAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);clock.setAdapter(clockAdapter);clock.setSelection("digital".equals(preferences.getString("clock-style","analog"))?1:0);clock.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int i,long id){preferences.edit().putString("clock-style",i==1?"digital":"analog").apply();}});options.addView(clock,new LinearLayout.LayoutParams(-1,dp(48)));
        LinearLayout right=new LinearLayout(this);right.setOrientation(LinearLayout.VERTICAL);right.setPadding(dp(16),dp(12),dp(16),dp(10));right.setBackground(card(CARD));LinearLayout.LayoutParams rightParams=new LinearLayout.LayoutParams(0,-1,6);rightParams.rightMargin=dp(14);columns.addView(right,rightParams);
        TextView listTitle=text("위젯 선택 및 순서",18,TEXT);listTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);right.addView(listTitle);right.addView(text("길게 눌러 이동하거나 버튼으로 켜고 끄세요",13,MUTED));
        LinearLayout groups=new LinearLayout(this);groups.setOrientation(LinearLayout.HORIZONTAL);right.addView(groups,new LinearLayout.LayoutParams(-1,0,1));disabledItems=widgetColumn(groups,"사용 안 함",false);enabledItems=widgetColumn(groups,"사용 중",true);LinearLayout tabs=new LinearLayout(this);page.addView(tabs,page.indexOfChild(columns));
        createPreview(columns);
        View[] pages={optionsScroll,right,railScroll};
        String[] labels={"화면 설정","위젯 구성","공조바 구성"};
        for(int i=0;i<labels.length;i++){
            final int index=i;
            Button tab=button(labels[i]);tabs.addView(tab,new LinearLayout.LayoutParams(0,dp(48),1));
            tab.setOnClickListener(v->{
                previewTab=index;previewClimateMode=null;
                for(int k=0;k<pages.length;k++){
                    pages[k].setVisibility(k==index?View.VISIBLE:View.GONE);
                    Button item=(Button)tabs.getChildAt(k);item.setSelected(k==index);
                    item.setTextColor(k==index?ACCENT:TEXT);item.setBackground(card(k==index?CARD:BG));
                }
                refreshPreview();
            });
        }
        tabs.getChildAt(state==null?0:Math.max(0,Math.min(2,state.getInt("tab")))).performClick();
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
        // Both front seats have heat/ventilation; rear seats have two heat levels.
        card.render(new int[]{6,6,0,0,1,0,0,1,2,2,0,0});
        return card;
    }

    private void refreshPreview(){
        if(previewHost==null||registry==null)return;
        if(previewPager!=null)previewSelectedKey=previewPager.selectedKey();
        if(previewPager!=null){previewPager.close();previewPager=null;}
        previewHost.removeAllViews();previewMessage("");
        boolean light=(getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)!=android.content.res.Configuration.UI_MODE_NIGHT_YES;
        int color=PanelPalette.color(preferences,light);previewHost.setBackgroundColor(Color.TRANSPARENT);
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
        previewPager.setLightTheme(light);previewPager.setStyle(preferences.getString("ui-style","pleos"));
        List<AddonDiscovery.Addon> found=AddonDiscovery.find(this),enabled=new ArrayList<>();
        for(WidgetRegistry.Widget widget:registry.all())if(registry.isEnabled(widget.id))for(AddonDiscovery.Addon addon:found)if(addon.key().equals(widget.id))enabled.add(addon);
        if(MediaOptions.page(preferences)){kr.blackr.split.media.MediaCard media=new kr.blackr.split.media.MediaCard(this,light,color);media.setTag("media");media.setSourceMode(0,true);previewPager.addExtraPage(media,"미디어");}
        if(preferences.getBoolean("climate-page",false)){kr.blackr.split.climate.ClimateCard card=climatePreview(light,color);card.setTag("climate");previewPager.addExtraPage(card,"열선 / 통풍");}
        previewPager.setPagesWithOrder(enabled,registry.savedOrder());previewPager.restoreSelection(previewSelectedKey);previewPager.setVisible(true);
    }
    @Override protected void onPause(){if(previewPager!=null)previewPager.setVisible(false);super.onPause();}
    @Override protected void onResume(){super.onResume();if(previewPager!=null)previewPager.setVisible(true);}
    @Override protected void onDestroy(){preferences.unregisterOnSharedPreferenceChangeListener(preferenceListener);if(previewPager!=null)previewPager.close();super.onDestroy();}
    @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);if(tabBar!=null)for(int i=0;i<tabBar.getChildCount();i++)if(tabBar.getChildAt(i).isSelected())state.putInt("tab",i);}
    private void paletteOption(LinearLayout parent,boolean light){
        String key=PanelPalette.key(light),caption=(light?"라이트":"블랙")+" 모드 배경";
        Button select=button(caption+" · "+PanelPalette.NAMES[preferences.getInt(key,0)]);
        parent.addView(select);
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
                        android.widget.EditText rgb=new android.widget.EditText(this);
                        rgb.setSingleLine();rgb.setText(String.format(java.util.Locale.ROOT,"#%06X",preferences.getInt(key+"-rgb",PanelPalette.color(preferences,light))&0xffffff));
                        android.app.AlertDialog picker=new android.app.AlertDialog.Builder(this).setTitle("커스텀 색상 · #RRGGBB").setView(rgb).setPositiveButton("적용",null).setNegativeButton("취소",null).create();
                        picker.show();picker.getButton(-1).setOnClickListener(ok->{
                            String value=rgb.getText().toString().trim();
                            if(!value.matches("#[0-9a-fA-F]{6}")){rgb.setError("#RRGGBB 형식으로 입력해 주세요");return;}
                            preferences.edit().putInt(key+"-rgb",Color.parseColor(value)).putInt(key,choice).apply();
                            select.setText(caption+" · "+PanelPalette.NAMES[choice]);picker.dismiss();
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
    private LinearLayout widgetColumn(LinearLayout groups,String heading,final boolean enabled){LinearLayout column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);column.setPadding(dp(8),dp(10),dp(8),dp(6));GradientDrawable box=card(enabled?0xff1c3739:0xff182930);box.setStroke(dp(1),enabled?0xff48706c:0xff40545b);column.setBackground(box);LinearLayout.LayoutParams columnParams=new LinearLayout.LayoutParams(0,-1,1);columnParams.setMargins(dp(4),dp(10),dp(4),0);groups.addView(column,columnParams);column.addView(text(heading,15,ACCENT));ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);rows.setMinimumHeight(dp(200));scroll.addView(rows);column.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));rows.setOnDragListener(new View.OnDragListener(){public boolean onDrag(View v,DragEvent event){switch(event.getAction()){case DragEvent.ACTION_DRAG_STARTED:return event.getLocalState() instanceof String;case DragEvent.ACTION_DROP:if(!(event.getLocalState() instanceof String))return false;String id=(String)event.getLocalState();if(!enabled&&BuiltinDefaults.CLOCK.equals(id))return false;LinearLayout target=(LinearLayout)v;int position=target.getChildCount();for(int i=0;i<target.getChildCount();i++){View child=target.getChildAt(i);if(event.getY()<child.getTop()+child.getHeight()/2f){position=i;break;}}try{int oldGroupIndex=0;boolean inSame=registry.isEnabled(id)==enabled;for(int i=0;inSame&&i<target.getChildCount();i++){Object tag=target.getChildAt(i).getTag();if(id.equals(tag)){oldGroupIndex=i;break;}}if(inSame&&oldGroupIndex<position)position--;registry.moveToGroup(id,enabled,Math.max(0,position));save();render();return true;}catch(IllegalArgumentException ignored){return false;}default:return true;}}});return rows;}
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
