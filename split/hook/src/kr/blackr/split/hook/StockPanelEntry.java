package kr.blackr.split.hook;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.net.Uri;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.ModContext;
import hmgapi.hook.ModEntry;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import kr.blackr.split.addons.AddonDiscovery;
import kr.blackr.split.addons.AddonPager;
import kr.blackr.split.addons.PageSwipeFrame;

/** Observes the stock panel; it never replaces the stock handle or opens the panel itself. */
public final class StockPanelEntry extends ModEntry {
    // Must remain false until the existing theme and diagnostic q.w() hooks
    // are removed and the target vehicle's window/priority inputs are verified.
    private static final boolean MEDIA_OFF_REPLACEMENT_READY=false;
    private static final Uri CONFIG = Uri.parse("content://kr.blackr.customsplit.config");
    private Handler ui;
    private MediaOffNoticeHook mediaOffNoticeHook;
    private boolean roundedPanel=true, themeStatusKnown, phoneStateObserved;
    private android.os.ResultReceiver pickerHost;
    private android.os.ResultReceiver airBlockHost;
    private AirBlockNotice airBlockNotice;
    private volatile android.os.ResultReceiver bluetoothNoticeReceiver;
    private volatile android.os.ResultReceiver smartVentNoticeReceiver;
    private BluetoothNoticeHost bluetoothNoticeHost;
    private volatile StockNoticeHost stockNoticeHost;
    /** Own panel over full-screen CarPlay, where the stock handle is hidden. */
    private ProjectionOverlay projectionOverlay;
    /** Heat/vent popup asked for while CarPlay is in front: it is shown in the CarPlay overlay panel (car, 1.3.1: nothing appeared). */
    private boolean climateProjection,climateOpenedProjection;
    private Boolean carplayForeground;
    private boolean carplayOverlayEnabled=true,attachingOverlay,connectedOsdHooked;
    private volatile boolean callBannerEnabled=true;
    private IncomingCallBanner incomingBanner;
    private boolean callBannerActive,answeredOpenPending;
    /** From the config snapshot; read on Binder threads. */
    private volatile boolean noticeCarplay=true,carplayAutoOpen;
    /** UI scan time when relayed stock cards were last drawable; 0 when not. */
    private volatile long stockNoticeReadyAt;
    private volatile android.os.ResultReceiver stockNoticeReceiver;
    private HandlerThread bluetoothNoticeReplyThread;
    private Handler bluetoothNoticeReplyWorker;
    private android.content.BroadcastReceiver airSafetyReceiver;
    private android.content.BroadcastReceiver cameraVisibilityReceiver;
    private final CameraVisibilityLease cameraVisibility=new CameraVisibilityLease();
    private android.content.BroadcastReceiver reverseEvidenceReceiver;
    private final ReverseEvidenceLease reverseEvidence=new ReverseEvidenceLease();
    private boolean airSafetyKnown,airSafetyReverse=true,airSafetyFullscreen=true;
    private long airSafetyAt;
    private android.app.Dialog appsDialog;
    private boolean railAppsDialog,railAppsLoading;
    private boolean pickerRegistrationLogged,pickerRegistrationErrorLogged;

    private boolean canShowApps() {
        return parent!=null && cover.attached() && !cover.showingStock() && active && mod!=null && mod.enabled()
                && !warmerShowing && climateRequest==0 && callGuard!=null && !callGuard.stockRequired()
                && Boolean.TRUE.equals(navigationForeground)
                && phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.INCOMING
                && phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.ACTIVE;
    }
    private void dismissApps(){
        if(appsDialog!=null){appsDialog.dismiss();appsDialog=null;}
        railAppsDialog=false;
    }
    private boolean moveAppsWindow(View decor,int dx,int dy,String tag){
        try{
            ViewGroup.LayoutParams raw=decor.getLayoutParams();
            if(!(raw instanceof WindowManager.LayoutParams))return false;
            WindowManager.LayoutParams current=(WindowManager.LayoutParams)raw;
            WindowManager.LayoutParams next=new WindowManager.LayoutParams();
            next.copyFrom(current);next.x+=dx;next.y+=dy;
            ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).updateViewLayout(decor,next);
            android.util.Log.i(tag,"picker correction via WindowManager: dx="+dx+", dy="+dy+", before="+current.x+","+current.y+", after="+next.x+","+next.y);
            return true;
        }catch(RuntimeException failure){android.util.Log.w(tag,"picker window correction failed",failure);return false;}
    }
    private boolean canShowRailApps(){
        return rail!=null && rail.hasAppsControl() && rail.isShown() && rail.getWindowToken()!=null
                && (rail==standaloneRail || (rail==panelRail && parent!=null && cover.attached() && !cover.showingStock()))
                && active && mod!=null && mod.enabled() && SystemClock.elapsedRealtime()-lastConfig<=3500
                && !warmerShowing && climateRequest==0 && callGuard!=null && !callGuard.stockRequired()
                && Boolean.TRUE.equals(navigationForeground)
                && phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.INCOMING
                && phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.ACTIVE;
    }
    private void openRailApps(){
        if(!canShowRailApps() || railAppsLoading || (appsDialog!=null&&appsDialog.isShowing()))return;
        final kr.blackr.split.climate.ClimateRail requestedRail=rail;
        railAppsLoading=true;
        new Thread(()->{
            List<RailApps.Entry> found;
            try{found=RailApps.discover(context);}catch(RuntimeException failure){found=new ArrayList<>();}
            final List<RailApps.Entry> entries=found;
            ui.post(()->{
                railAppsLoading=false;
                if(rail!=requestedRail || !canShowRailApps() || (appsDialog!=null&&appsDialog.isShowing()))return;
                if(entries.isEmpty()){
                    android.widget.Toast.makeText(context,"실행 가능한 앱이 없습니다",android.widget.Toast.LENGTH_SHORT).show();return;
                }
                final ArrayList<String> labels=new ArrayList<>(),keys=new ArrayList<>();
                for(RailApps.Entry entry:entries){labels.add(entry.label);keys.add(entry.key);}
                dismissApps();
                try{
                    android.app.Dialog opened=dev.neev.ccnc_media.AppSlotSheet.show(context,requestedRail,lightTheme,"Apps",labels,keys,index->{
                        if(index>=0 && index<entries.size() && rail==requestedRail && canShowRailApps()
                                && !RailApps.launch(context,entries.get(index)))
                            android.widget.Toast.makeText(context,"앱을 열 수 없습니다",android.widget.Toast.LENGTH_SHORT).show();
                    });
                    appsDialog=opened;railAppsDialog=true;
                    verifyRailAppsGeometry(opened);
                }catch(RuntimeException unavailable){
                    android.util.Log.w("CustomSplitApps","Cannot show rail Apps picker",unavailable);
                    android.widget.Toast.makeText(context,"앱 목록을 열 수 없습니다",android.widget.Toast.LENGTH_SHORT).show();
                }
            });
        },"split-rail-apps").start();
    }
    private void verifyRailAppsGeometry(final android.app.Dialog opened){
        final android.view.Window window=opened.getWindow();
        final View decor=window.getDecorView();
        final android.util.DisplayMetrics screen=new android.util.DisplayMetrics();
        ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(screen);
        final boolean[] accepted={false};
        final long deadline=SystemClock.elapsedRealtime()+1800;
        decor.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
            private int corrections;
            private long correctionAt;
            public boolean onPreDraw(){
                if(!opened.isShowing())return true;
                int[] location=new int[2];decor.getLocationOnScreen(location);
                View card=decor.findViewWithTag(dev.neev.ccnc_media.AppSlotSheet.FULLSCREEN_CONTENT_TAG);
                int[] cardLocation=new int[2];if(card!=null)card.getLocationOnScreen(cardLocation);
                int dx=-location[0],dy=-location[1];
                long now=SystemClock.elapsedRealtime();
                boolean retry=AppsPickerGeometry.correctionAvailable(corrections,correctionAt,now);
                AppsPickerGeometry.Action action=AppsPickerGeometry.nextFullscreen(screen.widthPixels,screen.heightPixels,
                        decor.getWidth(),decor.getHeight(),location[0],location[1],card==null?0:card.getWidth(),card==null?0:card.getHeight(),
                        cardLocation[0],cardLocation[1],!retry,now<deadline);
                if(action==AppsPickerGeometry.Action.ADJUST){
                    corrections++;correctionAt=now;if(!moveAppsWindow(decor,dx,dy,"CustomSplitApps"))action=AppsPickerGeometry.Action.REJECT;
                }
                if(action==AppsPickerGeometry.Action.ADJUST || action==AppsPickerGeometry.Action.WAIT){
                    // WindowManager applies updated attributes asynchronously; wait for the new frame.
                    ui.postDelayed(decor::invalidate,50);return false;
                }
                decor.getViewTreeObserver().removeOnPreDrawListener(this);
                if(action==AppsPickerGeometry.Action.REJECT){
                    WindowManager.LayoutParams lp=window.getAttributes();
                    android.util.Log.w("CustomSplitApps","Rail picker geometry rejected: frame="+decor.getWidth()+"x"+decor.getHeight()+"@"+location[0]+","+location[1]+", content="+(card==null?"missing":card.getWidth()+"x"+card.getHeight()+"@"+cardLocation[0]+","+cardLocation[1])+", x="+lp.x+", y="+lp.y);
                    opened.dismiss();return false;
                }
                accepted[0]=true;return true;
            }
        });
        ui.postDelayed(()->{if(!accepted[0]&&opened.isShowing())opened.dismiss();},2000);
    }
    private void openApps(Bundle request){
        if(request==null)return;
        android.os.ResultReceiver reply=request.getParcelable("reply");
        if(reply==null){android.util.Log.w("CcncAppsPicker","request has no reply receiver");return;}
        ArrayList<String> labels=request.getStringArrayList("labels"),keys=request.getStringArrayList("keys");
        boolean stockCall=callGuard!=null && callGuard.stockRequired();
        if(warmerShowing || climateRequest!=0 || stockCall
                || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING
                || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE){
            android.util.Log.i("CcncAppsPicker","split host blocked: warmer="+warmerShowing
                    +", climatePopup="+(climateRequest!=0)+", stockCall="+stockCall+", phone="+phoneState.kind);
            reply.send(2,null);return;
        }
        if(!canShowApps() || labels==null || keys==null || labels.isEmpty() || labels.size()!=keys.size()
                || SystemClock.elapsedRealtime()>=request.getLong("deadline",0)){
            android.util.Log.i("CcncAppsPicker","split host rejected: parent="+(parent!=null)+", attached="+cover.attached()+", stock="+cover.showingStock()+", active="+active+", mod="+(mod!=null&&mod.enabled())+", nav="+navigationForeground+", validList="+(labels!=null&&keys!=null&&!labels.isEmpty()&&labels.size()==keys.size())+", expired="+(SystemClock.elapsedRealtime()>=request.getLong("deadline",0)));
            reply.send(0,null);return;
        }
        dismissApps();
        try {
            final boolean[] rejected={false}, presented={false};
            final android.app.Dialog opened=dev.neev.ccnc_media.AppSlotSheet.show(context,parent,request.getBoolean("light"),
                    request.getString("heading"),labels,keys,index->{
                        if(!rejected[0]){
                            Bundle result=new Bundle();result.putInt("index",index);reply.send(2,result);
                        }
                    });
            appsDialog=opened;
            final android.view.Window window=opened.getWindow();
            final View decor=window.getDecorView();
            final android.util.DisplayMetrics screen=new android.util.DisplayMetrics();
            ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(screen);
            decor.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
                private int corrections;
                private long correctionAt;
                public boolean onPreDraw(){
                    if(!opened.isShowing())return true;
                    int[] location=new int[2];decor.getLocationOnScreen(location);
                    View card=decor.findViewWithTag(dev.neev.ccnc_media.AppSlotSheet.FULLSCREEN_CONTENT_TAG);
                    int[] cardLocation=new int[2];if(card!=null)card.getLocationOnScreen(cardLocation);
                    int dx=-location[0],dy=-location[1];
                    long now=SystemClock.elapsedRealtime();
                    boolean timely=now<request.getLong("deadline",0);
                    boolean retry=AppsPickerGeometry.correctionAvailable(corrections,correctionAt,now);
                    AppsPickerGeometry.Action action=AppsPickerGeometry.nextFullscreen(screen.widthPixels,screen.heightPixels,
                            decor.getWidth(),decor.getHeight(),location[0],location[1],card==null?0:card.getWidth(),card==null?0:card.getHeight(),
                            cardLocation[0],cardLocation[1],!retry,timely);
                    if(action==AppsPickerGeometry.Action.ADJUST){
                        corrections++;correctionAt=now;
                        if(!moveAppsWindow(decor,dx,dy,"CcncAppsPicker"))action=AppsPickerGeometry.Action.REJECT;
                    }
                    if(action==AppsPickerGeometry.Action.ADJUST || action==AppsPickerGeometry.Action.WAIT){
                        // LayoutParams can take more than one traversal to reach the window manager.
                        ui.postDelayed(decor::invalidate,50);return false;
                    }
                    decor.getViewTreeObserver().removeOnPreDrawListener(this);
                    if(action==AppsPickerGeometry.Action.REJECT){
                        android.view.WindowManager.LayoutParams lp=window.getAttributes();
                        android.util.Log.w("CcncAppsPicker","split picker geometry rejected: timely="+timely+", frame="+decor.getWidth()+"x"+decor.getHeight()+"@"+location[0]+","+location[1]+", content="+(card==null?"missing":card.getWidth()+"x"+card.getHeight()+"@"+cardLocation[0]+","+cardLocation[1])+", x="+lp.x+", y="+lp.y);
                        rejected[0]=true;opened.dismiss();reply.send(0,null);return false;
                    }
                    presented[0]=true;android.util.Log.i("CcncAppsPicker","split picker geometry accepted");reply.send(1,null);return true;
                }
            });
            ui.postAtTime(()->{
                if(appsDialog==opened && opened.isShowing() && !presented[0]){
                    android.util.Log.w("CcncAppsPicker","split picker draw timed out");rejected[0]=true;opened.dismiss();reply.send(0,null);
                }
            },SystemClock.uptimeMillis()+2000);
        }catch(RuntimeException unavailable){android.util.Log.w("CcncAppsPicker","split picker window failed",unavailable);reply.send(0,null);}
    }
    private final StockPanelCover cover = new StockPanelCover();
    private HandlerThread workerThread;
    private Handler climateWorker;
    private Handler worker;
    private android.database.ContentObserver climateHostObserver;
    private android.database.ContentObserver splitStateObserver;
    private View openingWindow;
    private final OpeningDrawObserver openingDrawObserver = new OpeningDrawObserver(this::scanBeforeOpeningDraw);
    private void observeOpeningWindow(View window) {
        openingWindow=window;
        openingDrawObserver.bind(window);
    }
    private boolean scanBeforeOpeningDraw() {
        if (ui==null || openingWindow==null || !openingWindow.isShown() || cover.attached()
                || mod==null || !mod.enabled() || !active) return true;
        if (Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)!=1) return true;
        // The new cover needs a layout pass. Only when it was actually attached,
        // cancel this frame; the next draw sees the laid-out cover. Phone, safety,
        // and stale-configuration checks remain in scan itself.
        ui.removeCallbacks(scan);
        scan.run();
        return !cover.attached();
    }
    private long openingScanUntil;
    private final Runnable openingScan=new Runnable(){public void run(){
        if(ui==null || mod==null || !mod.enabled() || !active || cover.attached() || SystemClock.uptimeMillis()>=openingScanUntil)return;
        ui.removeCallbacks(scan);scan.run();
        if(!cover.attached() && SystemClock.uptimeMillis()<openingScanUntil)ui.postDelayed(this,16);
    }};
    private void scanOpeningSoon(){
        if(ui==null)return;
        openingScanUntil=SystemClock.uptimeMillis()+1000;
        ui.removeCallbacks(openingScan);ui.post(openingScan);
    }
    private Context context;
    private ModContext mod;
    private boolean active, lightTheme, mediaBottom, mediaPage, climatePage, mediaPageVisible, showStockButton=true;
    private kr.blackr.split.climate.ClimateCard climateCard;
    private kr.blackr.split.climate.ClimateCard climatePopupCard;
    private kr.blackr.split.phone.PhonePanelOverlay climateOverlay;
    private boolean railEnabled;
    private String[] railItems;
    private int seatCycle;
    private boolean railCoversFooter=true;
    private kr.blackr.split.climate.ClimateRail rail;
    private View edgeWindow,widgetGripWindow,standaloneRail;
    private View edgeAnchor;
    private boolean edgeExpanded;
    private boolean railRequested;
    private final kr.blackr.split.core.PanelRailState panelRailState=new kr.blackr.split.core.PanelRailState();
    private int previousSplitState=-1;
    private volatile long climateSession;
    private volatile long climateEpoch;
    private volatile boolean climateHostReady;
    private volatile long climateShownRequest;
    private long climateRequest;
    private long lastClimateRequest, lastClimateSession;
    private final kr.blackr.split.core.ClimatePanelOwnership climatePanelOwnership=new kr.blackr.split.core.ClimatePanelOwnership();
    private final kr.blackr.split.core.ClimateRailRestore climateRailRestore=new kr.blackr.split.core.ClimateRailRestore();
    private long climateRailToken=-1;
    private long climateCloseGestureAt;
    // When the popup opened a closed panel, keep its card covering the page
    // until the stock panel itself has closed.
    private boolean climateClosingOwnedCover;
    private void cancelClimateRestore(){
        climateRailRestore.cancel();climateRailToken=-1;
        climatePanelOwnership.cancelPendingOpening();climatePanelOwnership.release();climateCloseGestureAt=0;
    }
    private final kr.blackr.split.climate.RailMediaState railMediaState=new kr.blackr.split.climate.RailMediaState();
    private void refreshMediaActions(){
        if(mediaCard!=null && mediaController!=null)
            mediaCard.setAvailable(mediaController.canOpen(),mediaController.canSkip(),mediaController.canToggle());
        if(rail!=null){rail.setMediaAvailable(mediaController!=null && mediaController.canToggle());rail.setMediaPlayback(railMediaState.playback());}
    }
    /** Share one feed between a visible media page and an independently opened rail. */
    private void syncMediaController(){
        if(mediaController==null)return;
        boolean ready=mod!=null&&mod.enabled()&&active&&callGuard!=null&&SystemClock.elapsedRealtime()-lastConfig<=3500;
        boolean priority=phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING
                ||phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE;
        try{priority=priority||(callGuard!=null&&callGuard.stockRequired());}
        catch(RuntimeException failure){ready=false;}
        boolean railVisible=rail!=null&&rail.hasMediaControl()&&rail.isShown()&&rail.getWindowToken()!=null;
        boolean pageVisible=parent!=null&&!cover.showingStock()&&mediaPageVisible
                &&(climateOverlay==null||!climateOverlay.isShowing())
                &&(phoneOverlay==null||!phoneOverlay.isShowing());
        if(kr.blackr.split.core.MediaUsePolicy.needsFeed(ready,priority,pageVisible,railVisible))mediaController.start();
        else mediaController.stop();
        refreshMediaActions();
    }
    private kr.blackr.split.media.MediaCard mediaCard;
    private kr.blackr.split.media.BluetoothMediaController mediaController;
    private StockPhoneFeed phoneFeed;
    private boolean phoneFeedReady;
    private StockPhoneEndControl phoneEndControl;
    private StockPhoneUiProbe phoneUiProbe;
    private kr.blackr.split.phone.PhoneCard phoneCard;
    private kr.blackr.split.phone.PhoneReplyPanel phonePanel;
    private kr.blackr.split.phone.PhonePanelOverlay phoneOverlay;
    private kr.blackr.split.core.PhoneState phoneState=kr.blackr.split.core.PhoneState.fromStock(0,null,null,-1);
    private volatile boolean phonePanelReady;
    private volatile boolean phoneHostWilling;
    private volatile long phoneSession;
    private int phoneCapabilities;
    private String displayedCaller="";
    private int phonePrivacy=-1;
    private long phoneOpenAttempt;
    private StockCallGuard callGuard;
    private final kr.blackr.split.core.PanelAutoClosePolicy closePolicy=new kr.blackr.split.core.PanelAutoClosePolicy();
    private boolean bootStateReady, isNewBoot;
    private Boolean navigationForeground;
    private long stockVoiceSince;
    private boolean warmerShowing;
    private PanelHeightLease heightLease;
    private View reservedRoot;
    private volatile int visibleRailWidth;
    private volatile boolean railIsShown;
    private volatile boolean geometrySafe, geometryPreparing;
    private int panelColor=0xff20242b;
    private boolean showWheel=true;
    private boolean themeEnabled, themeBarVisible;
    private long lastConfig, lastCloseRequest;
    private ArrayList<String> keys = new ArrayList<String>();
    private ViewGroup parent;
    private AddonPager pager;
    // New Kakao i answer: a pop-up card over the pages like 열선 / 통풍, never a page (the user 2026-12-16).
    static final long VOICE_POPUP_MS=10000,VOICE_OPEN_WAIT_MS=8000;
    private int lastVoiceAnswerSeq=-1;private long voiceAnswerAt,voiceAnswerOpenAttempt,voiceShownAt;
    private Bundle voiceAnswer;private boolean voiceOwnsPanel,voiceClosing;
    private kr.blackr.split.voice.VoiceAnswerCard voiceCard;
    private VoiceAnswerWindow voiceWindow;
    private kr.blackr.split.phone.PhonePanelOverlay voicePopup;
    private TextView status, title;
    private android.widget.Button stockButton;
    private LinearLayout indicator;
    private int indicatorPage=-1;
    private void flashIndicator(){
        if(indicator==null)return;
        indicator.animate().cancel();
        indicator.setAlpha(1f);
        indicator.animate().alpha(0f).setStartDelay(2000).setDuration(400).start();
    }
    private final Runnable poll = new Runnable() { public void run() {
        Bundle snapshot = null;
        try { snapshot = context.getContentResolver().call(CONFIG, "snapshot", null, null); }
        catch (RuntimeException ignored) { }
        try {
            Bundle host=new Bundle();
            host.putParcelable("apps_host",pickerHost);
            context.getContentResolver().call(CONFIG,"apps_picker_register",null,host);
            if(!pickerRegistrationLogged){android.util.Log.i("CcncAppsPicker","split host registered");pickerRegistrationLogged=true;}pickerRegistrationErrorLogged=false;
        } catch(RuntimeException failure) { pickerRegistrationLogged=false;if(!pickerRegistrationErrorLogged){android.util.Log.w("CcncAppsPicker","split host registration failed",failure);pickerRegistrationErrorLogged=true;} }
        try {Bundle host=new Bundle();host.putParcelable("host",airBlockHost);context.getContentResolver().call(CONFIG,"air_notice_register",null,host);}
        catch(RuntimeException ignored){}
        try {Bundle host=new Bundle();boolean enabled=mod!=null&&mod.enabled();host.putParcelable("host",enabled?bluetoothNoticeReceiver:null);host.putParcelable("air_host",enabled?smartVentNoticeReceiver:null);host.putParcelable("stock_host",enabled?stockNoticeReceiver:null);context.getContentResolver().call(CONFIG,"bt_notice_register",null,host);}
        catch(RuntimeException ignored){}
        Bundle climateSnapshot=null;
        try { climateSnapshot=context.getContentResolver().call(CONFIG,"climate_bridge_state",null,null); }
        catch(RuntimeException ignored) { }
        final Bundle receivedClimate=climateSnapshot;
        Bundle climateHost=null;
        try {Bundle beat=new Bundle();beat.putBoolean("available",climateHostReady);beat.putLong("shown",climateShownRequest);
            climateHost=context.getContentResolver().call(CONFIG,"climate_bridge_host",null,beat);}
        catch(RuntimeException ignored) { }
        final Bundle receivedClimateHost=climateHost;
        // 1.3.0 on the car: asking the providers (onDoCommand(1)) opened the EV charging station screen every five minutes.
        // That command is a button press of the stock page, not a data request: never sent again. Only the replay stays.
        try{StockStatusTap.replay(context);}catch(RuntimeException | LinkageError ignored){}
        final splitbar.ThemeModStatusReader.State themeStatus=splitbar.ThemeModStatusReader.read();
        final boolean themePresent = themeStatus==splitbar.ThemeModStatusReader.State.ENABLED;
        final Bundle result = snapshot;
        final android.content.ComponentName top = readForegroundActivity();
        final boolean warmer = top != null && "com.hkmc.telematics.service.apps.climate".equals(top.getPackageName())
                && "com.hkmc.telematics.service.apps.climate.activities.SeatHeatVentPopup".equals(top.getClassName());
        // The restyled voice window is only a pill at the top: keep the split widget as it was (the user 2026-12-16).
        final boolean voiceTop = top != null && "com.mobis.voicehandler".equals(top.getPackageName());
        final boolean voiceOverlay = voiceTop && result != null && result.getBoolean("voice_overlay",false);
        // Held VR_START: hand it to the stock split only when the stock voice screen (not the pill) is up.
        final boolean voiceSkinOn = result == null || result.getBoolean("voice_skin_on",true);
        final int voiceAnswerSeq = result == null ? -1 : result.getInt("voice_answer_seq",-1);
        final boolean voiceAnswerOpen = result == null || result.getBoolean("voice_answer_open",true);
        Bundle latestAnswer=null;
        if(voiceAnswerOpen && voiceAnswerSeq>0 && lastVoiceAnswerSeq>=0 && voiceAnswerSeq>lastVoiceAnswerSeq){
            try{latestAnswer=context.getContentResolver().call(CONFIG,"voice_answer_latest",null,null);}catch(RuntimeException ignored){}
        }
        final Bundle receivedAnswer=latestAnswer;
        ui.post(new Runnable(){public void run(){
            // the user 2026-12-16 22:55: voice folds the widget first (clock back to the centre), then voice opens:
            // the stock VR_START goes to the stock split at once, as on a stock car.
            VoiceSplitGate.setHold(false);
            // A new Kakao i answer (weather, …): pop the answer card over the split (the user 2026-12-16).
            if(voiceAnswerSeq>=0){
                if(lastVoiceAnswerSeq>=0 && voiceAnswerSeq>lastVoiceAnswerSeq && voiceAnswerOpen && receivedAnswer!=null && receivedAnswer.containsKey("seq")){
                    // the user 2026-12-18: the answer comes while voice recognition is on screen, so it is its own card window
                    // (same place and look), not a page of the split widget; the widget is neither opened nor used.
                    voiceAnswer=receivedAnswer;
                    BluetoothNoticeHost.State where=stockNoticeEvidence();
                    boolean shown=false;
                    if(where!=null && where.permitted && where.layout!=null && where.layout.valid()){
                        if(voiceWindow==null)voiceWindow=new VoiceAnswerWindow(context,ui);
                        shown=voiceWindow.show(receivedAnswer,where.layout);
                    }
                    android.util.Log.i("CustomSplitVoice","answer window seq="+voiceAnswerSeq+" shown="+shown);
                }
                lastVoiceAnswerSeq=voiceAnswerSeq;
            }
            // The split stays open under voice recognition: the voice screen simply covers it (the user 2026-12-16).
            // The held VR_START is no longer handed to the stock split, which would fold the panel.
            stockVoiceSince=voiceTop && !voiceOverlay ? (stockVoiceSince==0?SystemClock.elapsedRealtime():stockVoiceSince) : 0;
            // The stock voice screens (result list, "이 장소로 안내할까요?") sit in the right half, under the open
            // widget: with the widget open no list showed (the user 2026-12-16 22:55). While a stock voice screen is up the
            // split windows go see-through and let touches pass; the widget stays open and comes back after.
            // the user 2026-12-17: this was left switched off (always false) and the split windows stayed over the stock
            // "이 장소로 안내할까요?" / list screens. On again: see-through while a stock voice screen (not the pill) is up.
            stockVoiceCover(stockVoiceSince!=0);
        }});
        // Voice recognition is never a departure from the map, also before the skin has reported in: the first
        // 0.1-0.5 s used to count as "left navigation" and fold the open widget (the user 2026-12-16 22:42:12).
        final Boolean navForeground = top == null || warmer || voiceOverlay || "com.android.systemui".equals(top.getPackageName())
                || "com.mobis.voicehandler".equals(top.getPackageName())
                ? null : Boolean.valueOf("com.mnsoft.navi".equals(top.getPackageName()));
        final Boolean newBoot=readNewBoot();
        // Phone projection in front: CarPlay (dipo) or Android Auto (projection.sink, its one activity ui.MainActivity). Both are
        // full-screen and hide the stock split handle, so both get the own overlay panel (the user 2026-12-18).
        final Boolean carplayTop=top==null?null:Boolean.valueOf("com.daudio.app.dipo".equals(top.getPackageName())||"com.google.android.projection.sink".equals(top.getPackageName()));
        int currentPhoneCaps=0,currentPrivacy=-1;long currentPhoneSession=0;String currentCaller="";
        try{Bundle beat=new Bundle();beat.putBoolean("ready",phonePanelReady);beat.putBoolean("willing",phoneHostWilling);beat.putLong("session",phoneSession);Bundle phone=context.getContentResolver().call(CONFIG,"phone_bridge_panel",null,beat);if(phone!=null){currentPhoneCaps=phone.getInt("capabilities",0);currentCaller=phone.getString("caller","");currentPrivacy=phone.getInt("privacy",-1);currentPhoneSession=phone.getLong("session",0);}}catch(RuntimeException ignored){}
        final int receivedPhoneCaps=currentPhoneCaps;
        final String receivedCaller=currentCaller;
        final int receivedPrivacy=currentPrivacy;
        final long receivedSession=currentPhoneSession;
        boolean observedVisible=false;
        try { Bundle beat=new Bundle();beat.putBoolean("active",geometrySafe);beat.putBoolean("preparing",geometryPreparing);beat.putInt("rail_width",visibleRailWidth);beat.putBoolean("rail_shown",railIsShown);context.getContentResolver().call(CONFIG,"theme_bar_heartbeat",null,beat);Bundle state=context.getContentResolver().call(CONFIG,"theme_bar_state",null,null);observedVisible=state!=null&&state.getBoolean("active",false)&&state.getBoolean("visible",false); } catch(RuntimeException ignored) { }
        final boolean barVisible=observedVisible;
        ui.post(new Runnable() { public void run() {
            warmerShowing=warmer;themeEnabled=themePresent;themeStatusKnown=themeStatus==splitbar.ThemeModStatusReader.State.ENABLED || themeStatus==splitbar.ThemeModStatusReader.State.DISABLED_OR_ABSENT;themeBarVisible=barVisible;navigationForeground=navForeground;carplayForeground=carplayTop;phoneCapabilities=receivedPhoneCaps;displayedCaller=receivedCaller;phonePrivacy=receivedPrivacy;phoneSession=receivedSession;renderPhone();
            climateSession=receivedClimate==null?0:receivedClimate.getLong("session",0);
            if(rail!=null)rail.render(receivedClimate==null?null:receivedClimate.getIntArray("state"));
            if(climateCard!=null)climateCard.render(receivedClimate==null?null:receivedClimate.getIntArray("state"));
            if(climatePopupCard!=null)climatePopupCard.render(receivedClimate==null?null:receivedClimate.getIntArray("state"));
            if(!bootStateReady && newBoot!=null){bootStateReady=true;isNewBoot=newBoot.booleanValue();}
            if (result == null) { active = false; keys.clear(); }
            else {
                active = result.getBoolean("active", false);
                boolean nextLight=(context.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_NO;
                String uiMode=result.getString("ui_mode");
                if("white".equals(uiMode))nextLight=true;else if("black".equals(uiMode))nextLight=false;
                String mediaMode=result.getString("media_mode","off");boolean nextMedia=result.getBoolean("keep_bottom_bar","bottom".equals(mediaMode)), nextPage=result.getBoolean("media_page_enabled","page".equals(mediaMode));
                boolean nextClimate=result.getBoolean("climate_page_enabled",false);
                roundedPanel=result.getBoolean("rounded_panel",true);cover.setRounded(roundedPanel);
                boolean nextStockButton=result.getBoolean("show_stock_button",true);
                boolean nextCoverage=result.getBoolean("rail_covers_footer",true);
                seatCycle=result.getInt("seat_cycle",0);
                railItems=result.getStringArray("rail_items");
                if(rail!=null){rail.setOrder(seatCycle);rail.setWheelVisible(railItems!=null || showWheel);rail.setItems(railItems);}
                boolean nextRail=result.getBoolean("climate_rail",false);
                carplayOverlayEnabled=result.getBoolean("carplay_overlay",true);
                callBannerEnabled=result.getBoolean("call_banner",true);
                noticeCarplay=result.getBoolean("notice_carplay",true);carplayAutoOpen=result.getBoolean("carplay_auto_open",false);
                // Widget and notices have their own looks (the user 2026-12-18); an older provider has only ui_style.
                boolean styleChanged=BluetoothConnectionNotice.widgetStyle(result.getString("ui_style"));
                String noticeStyle=result.getString("notice_style");
                if(BluetoothConnectionNotice.style(noticeStyle!=null?noticeStyle:result.getString("ui_style")))styleChanged=true;
                UiColors.tintLight=result.getInt("notice_tint_light",0);UiColors.tintDark=result.getInt("notice_tint_dark",0);
                int nextColor=UiColors.background(nextLight,result.getInt(nextLight?"palette_light":"palette_dark",nextLight?0xff45545f:0xff20242b));
                boolean nextWheel=result.getBoolean("wheel_button",true);
                if(nextColor!=panelColor || nextWheel!=showWheel || nextRail!=railEnabled || nextCoverage!=railCoversFooter || nextLight!=lightTheme || styleChanged || nextMedia!=mediaBottom || nextPage!=mediaPage || nextClimate!=climatePage || nextStockButton!=showStockButton){panelColor=nextColor;showWheel=nextWheel;railEnabled=nextRail;railCoversFooter=nextCoverage;closeRailEdge();lightTheme=nextLight;mediaBottom=nextMedia;mediaPage=nextPage;climatePage=nextClimate;showStockButton=nextStockButton;detach();}
                ArrayList<String> next = result.getStringArrayList("selected");
                keys = next == null ? new ArrayList<String>() : next;
                long now=SystemClock.elapsedRealtime();lastConfig=now;
                long requested=result.getLong("close_at",0);
                if(active && requested>lastCloseRequest && requested<=now && now-requested<3000){
                    lastCloseRequest=requested;
                    if(Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==1)stockClose();
                }
            }
            long requestedClimate=receivedClimateHost==null?0:receivedClimateHost.getLong("request",0);
            boolean wanted=receivedClimateHost!=null&&receivedClimateHost.getBoolean("wanted",false);
            int splitState=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1);
            if(wanted && climateHostReady && climateSession>0 && (splitState==0||splitState==1)
                    && requestedClimate>0 && (requestedClimate!=lastClimateRequest||climateSession!=lastClimateSession)){
                lastClimateSession=climateSession;
                lastClimateRequest=requestedClimate;
                climateRequest=requestedClimate;
                climateClosingOwnedCover=false;
                climatePanelOwnership.keepForNewPopup();
                climateRailRestore.reopened(climateRailToken);
                if(climatePopupCard!=null){climatePopupCard.animate().cancel();climatePopupCard.setTranslationX(0);}
                if(splitState==0 && Boolean.TRUE.equals(carplayForeground)){
                    // The stock split panel cannot open over CarPlay; the overlay panel hosts the popup instead (see scan).
                    climateProjection=true;android.util.Log.i("SplitClimatePopup","carplay overlay host requested");
                }else if(splitState==0 && !climatePanelOwnership.ownsPanel() && !climatePanelOwnership.openingPending()){
                    climateRailToken=climateRailRestore.capture(SystemClock.uptimeMillis(),splitState,railRequested);
                    boolean[] dispatched={false};stockClose(dispatched);
                    if(dispatched[0])climatePanelOwnership.openingDispatched(SystemClock.uptimeMillis());
                    else {climateRailRestore.cancel();climateRailToken=-1;}
                }
                ui.removeCallbacks(scan);ui.post(scan);
            }else if(!wanted&&climateRequest!=0&&(requestedClimate==0||requestedClimate==climateRequest)){closeClimatePopup(true);ui.removeCallbacks(scan);ui.post(scan);}
        }});
        if (worker != null) worker.postDelayed(this, 1000);
    }};
    private final AirCleaningNotice airNotice=new AirCleaningNotice();
    private final Runnable scan = new Runnable() { public void run() {
        try {
            if(appsDialog!=null && (!appsDialog.isShowing() || !(railAppsDialog?canShowRailApps():canShowApps())))dismissApps();
            phoneHostWilling=mod!=null&&mod.enabled()&&active&&callGuard!=null&&phoneFeedReady&&SystemClock.elapsedRealtime()-lastConfig<=3500;
            boolean incoming=phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING && (phoneCapabilities&3)==3;
            boolean activePhone=phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE&&phoneEndControl!=null&&phoneEndControl.canEnd();
            boolean noticeEnabled=mod!=null && mod.enabled() && active && callGuard!=null && !callGuard.stockRequired()
                    && !incoming && !activePhone && !warmerShowing && SystemClock.elapsedRealtime()-lastConfig<=3500;
            airNotice.update(noticeEnabled?window("SS_OSD_Window",2046):null, rail!=null && rail.isShown()?rail.getWidth():0);
            if(airBlockNotice!=null)airBlockNotice.validate();
            climateHostReady=mod!=null&&mod.enabled()&&active&&callGuard!=null&&!incoming&&!activePhone
                    &&!callGuard.stockRequired()&&climateSession>0&&SystemClock.elapsedRealtime()-lastConfig<=3500;
            if(incoming||activePhone||(callGuard!=null&&callGuard.stockRequired())){
                climateRailRestore.cancel();climateRailToken=-1;climateCloseGestureAt=0;
                if(climateRequest!=0)closeClimatePopup(false);
                else climatePanelOwnership.release();
            }
            if (mod == null || !mod.enabled() || !active || callGuard == null || (callGuard.stockRequired()&&!incoming&&!activePhone) || SystemClock.elapsedRealtime()-lastConfig > 3500) {
                cancelClimateRestore();
                observeOpeningWindow(null);
                if(projectionOverlay!=null)projectionOverlay.destroy();
                closeRailEdge();detach();
            } else {
                View root = window("com.mobis.splitscreen.right", 2045);
                observeOpeningWindow(root);
                int state = Settings.System.getInt(context.getContentResolver(), "split_screen_status", -1);
                panelRailState.onSplitState(state);
                if((state==0||state==1)&&state!=previousSplitState){
                    railRequested=false;
                    previousSplitState=state;
                }
                boolean phonePriority=incoming||activePhone||(callGuard!=null&&callGuard.stockRequired());
                long climateNow=SystemClock.uptimeMillis();
                if(climatePanelOwnership.observeOpening(climateNow,state,phonePriority,climateRequest!=0))climateRailRestore.openedOwned(climateRailToken);
                if(!climatePanelOwnership.openingPending()&&!climatePanelOwnership.ownsPanel()&&climateCloseGestureAt==0){climateRailRestore.cancel();climateRailToken=-1;}
                if(state==0 && climateCloseGestureAt!=0){
                    climateCloseGestureAt=0;climatePanelOwnership.release();
                    if(climateRequest!=0&&!phonePriority){
                        boolean[] dispatched={false};stockClose(dispatched);
                        if(dispatched[0])climatePanelOwnership.openingDispatched(climateNow);
                        else {climateRailRestore.cancel();climateRailToken=-1;}
                    }else{
                        Boolean restore=climateRailRestore.observe(climateRailToken,climateNow,state,phonePriority);
                        if(restore!=null)railRequested=restore.booleanValue();
                        climateRailToken=-1;
                    }
                }
                if(climatePanelOwnership.shouldClose(climateNow,state,phonePriority) && climateRequest==0
                        && (climateCloseGestureAt==0 || climateNow-climateCloseGestureAt>=1200)){
                    boolean[] dispatched={false};stockClose(dispatched);
                    if(dispatched[0])climateCloseGestureAt=climateNow;
                }
                if(climateClosingOwnedCover && climateRequest==0
                        && !climatePanelOwnership.ownsPanel() && !climatePanelOwnership.openingPending()){
                    climateClosingOwnedCover=false;
                    if(climateOverlay!=null)climateOverlay.hide();
                }
                if(!climatePanelOwnership.ownsPanel()&&!climatePanelOwnership.openingPending()&&climateCloseGestureAt!=0&&state!=0){
                    climateRailRestore.cancel();climateRailToken=-1;climateCloseGestureAt=0;
                }
                if(edgeRestorePending||(stockGripLease!=null&&!stockGripLease.acquired()))closeRailEdge();
                if (state==0 && railEnabled && Boolean.TRUE.equals(navigationForeground) && !warmerShowing) {
                    View anchor=window("SS_Button_Window",2026);
                    if(anchor!=null && anchor.isShown() && anchor.getWindowToken()!=null) {
                        if(!stockGripPositionValid(anchor))closeRailEdge();
                        else if(edgeWindow==null || edgeAnchor!=anchor || edgeExpanded!=railRequested || !stockGripPositionMatches(anchor)) showRailEdge(anchor,railRequested,false);
                    } else closeRailEdge();
                } else closeRailEdge();
                // Incoming call as a top banner (받기·끊기); answering opens the widget on the call.
                callBannerActive=incoming && callBannerEnabled && showIncomingBanner();
                if(!callBannerActive && incomingBanner!=null && incomingBanner.showing())incomingBanner.clear();
                if(callBannerActive){
                    answeredOpenPending=true;
                    boolean bannerReady=incomingBanner.visible();
                    if(phonePanelReady!=bannerReady){phonePanelReady=bannerReady;postPhoneHeartbeat();}
                }else if(activePhone && answeredOpenPending){
                    answeredOpenPending=false;
                    if(state==0){phoneOpenAttempt=SystemClock.elapsedRealtime();stockClose();}
                }else if(!incoming && !activePhone)answeredOpenPending=false;
                if(voiceAnswerAt!=0){
                    long now=SystemClock.elapsedRealtime();
                    if(now-voiceAnswerAt>VOICE_OPEN_WAIT_MS||phonePriority||climateRequest!=0||warmerShowing){voiceAnswerAt=0;if(voiceShownAt==0)voiceOwnsPanel=false;}
                    else if(state==0&&now-voiceAnswerOpenAttempt>2500){
                        voiceAnswerOpenAttempt=now;
                        boolean[] dispatched={false};stockClose(dispatched);
                        if(dispatched[0])voiceOwnsPanel=true;
                    }
                }
                if(voiceShownAt!=0&&!voiceClosing&&(phonePriority||climateRequest!=0||SystemClock.elapsedRealtime()-voiceShownAt>VOICE_POPUP_MS))closeVoicePopup(!phonePriority&&climateRequest==0);
                if(!callBannerActive&&incoming&&state==0&&SystemClock.elapsedRealtime()-phoneOpenAttempt>2500){phoneOpenAttempt=SystemClock.elapsedRealtime();stockClose();}
                if(state>=0&&!incoming&&!activePhone&&climateRequest==0&&!climatePanelOwnership.ownsPanel()&&!climatePanelOwnership.openingPending()){boolean open=state==1;boolean close=(bootStateReady&&closePolicy.onBoot(isNewBoot,open,false)) || closePolicy.onForeground(navigationForeground,open,false);if(close){stockClose();detach();syncMediaController();ui.postDelayed(this,250);return;}}
                boolean cameraShown=cameraVisibility.confirmedVisible(SystemClock.elapsedRealtime());
                boolean climateOverCarplay=climateProjection && climateRequest!=0 && Boolean.TRUE.equals(carplayForeground) && state==0
                        && !phonePriority && !cameraShown;
                boolean climateLeaving=climateOpenedProjection && climateRequest==0 && climateOverlay!=null && climateOverlay.isShowing();
                boolean projectionAllowed=(carplayOverlayEnabled && Boolean.TRUE.equals(carplayForeground) && state==0
                        && !phonePriority && !warmerShowing && !cameraShown) || climateOverCarplay || climateLeaving;
                if(projectionOverlay==null)projectionOverlay=new ProjectionOverlay(context,projectionPort());
                projectionOverlay.update(projectionAllowed,railEnabled);
                if(climateOverCarplay && !projectionOverlay.isOpen()){
                    projectionOverlay.open();climateOpenedProjection=projectionOverlay.isOpen();
                    android.util.Log.i("SplitClimatePopup","carplay overlay opened="+climateOpenedProjection);
                    ui.postDelayed(scan,80);ui.postDelayed(scan,250);
                }
                if(climateRequest==0 && !climateLeaving){
                    // The panel was opened only for the popup: fold it again once the card has left.
                    if(climateOpenedProjection){climateOpenedProjection=false;projectionOverlay.close();}
                    climateProjection=false;
                }
                if(projectionOverlay.isOpen()){
                    FrameLayout overlayFrame=projectionOverlay.frame();
                    if(projectionOverlay.owns(parent) && climateRequest!=0 && climateOverlay!=null && climatePopupCard!=null && !cover.showingStock()
                            && !(phoneOverlay!=null&&phoneOverlay.isShowing())){
                        boolean alreadyShowing=climateOverlay.isShowing();
                        if(climateOverlay.show()){
                            if(climateShownRequest!=climateRequest){climateShownRequest=climateRequest;wakeConfigWorker();android.util.Log.i("SplitClimatePopup","shown over carplay");}
                            if(!alreadyShowing && overlayFrame!=null){climatePopupCard.setTranslationX(overlayFrame.getWidth());climatePopupCard.animate().translationX(0).setDuration(280).start();}
                        }
                    }else if(climateRequest!=0 && climateProjection)ui.postDelayed(scan,120);
                    if(!projectionOverlay.owns(parent) && overlayFrame!=null && overlayFrame.getWidth()>0 && overlayFrame.getHeight()>0){
                        detach();attachingOverlay=true;try{attach(overlayFrame);}finally{attachingOverlay=false;}
                    }
                    if(projectionOverlay.owns(parent) && cover.attached() && pager!=null){
                        // 1.3.3 on the car: the clock page covered the heat/vent card here; pages stay hidden while a card is up, as on the map.
                        boolean cardUp=(climateOverlay!=null&&climateOverlay.isShowing())||(phoneOverlay!=null&&phoneOverlay.isShowing())||(voicePopup!=null&&voicePopup.isShowing());
                        if(!cardUp)updatePages();
                        // 1.3.4 on the car: the page's "연결 중" line stayed above the card (the page was hidden before it connected).
                        if(cardUp){if(status!=null)status.setVisibility(View.GONE);if(indicator!=null)indicator.setVisibility(View.GONE);if(stockButton!=null)stockButton.setVisibility(View.GONE);}
                        else {if(indicator!=null)indicator.setVisibility(View.VISIBLE);if(stockButton!=null)stockButton.setVisibility(View.VISIBLE);}
                        pager.setVisible(!cover.showingStock()&&!cardUp);
                    }
                } else {
                int id = root == null ? 0 : root.getResources().getIdentifier("main_view", "id", "com.mobis.splitscreen.right");
                View candidate = id == 0 ? null : root.findViewById(id);
                if (state != 1 || root == null || !root.isShown() || !(candidate instanceof FrameLayout)
                        || !candidate.isShown() || candidate.getWidth() <= 0 || candidate.getHeight() <= 0) detach();
                else {
                    if (candidate != parent || !cover.attached()) { detach(); attach((FrameLayout) candidate); }
                    if((incoming||activePhone)&&climateRequest!=0)closeClimatePopup(false);
                    if(phoneOverlay!=null){if(((incoming&&!callBannerActive)||activePhone)&&!cover.showingStock()){phoneOverlay.show();renderPhone();}else if((!incoming||callBannerActive)&&!activePhone)phoneOverlay.hide();}
                    boolean displayingPhone=phoneOverlay!=null&&phoneOverlay.isShowing();
                    if(!displayingPhone&&climateRequest!=0&&climateOverlay!=null&&!cover.showingStock()){
                        boolean alreadyShowing=climateOverlay.isShowing();
                        if(climateOverlay.show()){
                            if(climateShownRequest!=climateRequest){climateShownRequest=climateRequest;wakeConfigWorker();}
                            if(!alreadyShowing){climatePopupCard.setTranslationX(candidate.getWidth());climatePopupCard.animate().translationX(0).setDuration(280).start();}
                        }
                    }
                    if(!displayingPhone&&climateRequest==0&&voiceAnswerAt!=0&&voicePopup!=null&&!cover.showingStock()&&!(climateOverlay!=null&&climateOverlay.isShowing())){
                        voiceCard.render(voiceAnswer);
                        if(voicePopup.isShowing()||voicePopup.show()){
                            voiceCard.animate().cancel();voiceClosing=false;
                            if(voiceShownAt==0){voiceCard.setTranslationX(candidate.getWidth());voiceCard.animate().translationX(0).setDuration(280).start();}
                            voiceShownAt=SystemClock.elapsedRealtime();voiceAnswerAt=0;
                            android.util.Log.i("CustomSplitVoice","answer popup shown ownsPanel="+voiceOwnsPanel);
                        }
                    }
                    boolean displayingClimate=(climateOverlay!=null&&climateOverlay.isShowing())||(voicePopup!=null&&voicePopup.isShowing());
                    if(indicator!=null)indicator.setVisibility(displayingPhone||displayingClimate?View.GONE:View.VISIBLE);if(stockButton!=null)stockButton.setVisibility(displayingPhone||displayingClimate?View.GONE:View.VISIBLE);if(displayingPhone||displayingClimate){if(title!=null)title.setVisibility(View.GONE);if(status!=null)status.setVisibility(View.GONE);}
                    boolean nextPhoneReady=callBannerActive?incomingBanner.visible():incoming&&phoneOverlay!=null&&phoneOverlay.isShowing()&&candidate.isShown();if(phonePanelReady!=nextPhoneReady){phonePanelReady=nextPhoneReady;postPhoneHeartbeat();}
                    boolean panelRailAvailable=railEnabled && !cover.showingStock() && !warmerShowing;
                    boolean showPanelRail=panelRailState.showPanelRail(panelRailAvailable);
                    updatePanelRail(root, candidate, showPanelRail);
                    updatePanelRailGrip(root, panelRailAvailable, showPanelRail);
                    cover.setWarmerDimmed(warmerShowing);
                    updateReservation(root);
                    if (pager != null) { boolean showingPhone=phoneOverlay!=null&&phoneOverlay.isShowing();if(!showingPhone&&!displayingClimate)updatePages();pager.setVisible(!cover.showingStock()&&!showingPhone&&!displayingClimate); }
                }
                }
            }
        } catch (RuntimeException ignored) { airNotice.clear(); if(incomingBanner!=null)incomingBanner.clear(); callBannerActive=false; if(projectionOverlay!=null)projectionOverlay.destroy(); detach(); }
          catch (ReflectiveOperationException ignored) { airNotice.clear(); detach(); }
          catch (LinkageError failure) { airNotice.clear(); android.util.Log.e("CustomSplitMedia","Panel API unavailable",failure); detach(); }
        if(bluetoothNoticeHost!=null)bluetoothNoticeHost.validate();if(stockNoticeHost!=null)stockNoticeHost.validate();
        if(connectedOsdHooked){
            BluetoothNoticeHost.State ready=stockNoticeHost==null?null:stockNoticeEvidence();
            stockNoticeReadyAt=ready!=null && ready.permitted && ready.layout!=null && ready.layout.valid()?SystemClock.elapsedRealtime():0;
        }
        syncMediaController();
        if(rail!=null)rail.setAppsAvailable(canShowRailApps());
        int width=railCoversFooter && rail!=null && rail.isShown() && rail.getWindowToken()!=null ? rail.getWidth() : 0;
        boolean shown=rail!=null && rail.isShown() && rail.getWindowToken()!=null;
        if(width!=visibleRailWidth || shown!=railIsShown){visibleRailWidth=width;railIsShown=shown;postHeartbeat();}
        ui.postDelayed(this, 250);
    }};
    /**
     * The stock launcher menu and its editor (HomeSetting) crash on HMG-API's made-up tiles: the editor's
     * second page threw as soon as the HMG-API tile came into view (the user 2026-12-16). The ccNC app drawer
     * lists these apps from the package manager (RailApps), so they are taken out of the stock menu only.
     */
    @Override public void zygoteInit(ModContext m) {
        removeStockTiles();
        // The voice app starts ~10 s after boot; on some boots its own appLoaded never hooked the skin
        // (car 2026-12-16 19:30: onResume ran, no skin log at all). Hook in the zygote; class-name checked.
        VoiceSkin.install(m,null);
    }
    /** HMG-API reads its tile list when the menu loads; trimmed again in the menu apps themselves. */
    static void removeStockTiles() {
        try{
            Class<?> mods=Class.forName("hmgapi.hook.Mods");
            java.lang.reflect.Field list=mods.getDeclaredField("launcher");list.setAccessible(true);
            java.util.List<?> entries=(java.util.List<?>)list.get(null);
            int removed=0;
            synchronized(mods){
                for(java.util.Iterator<?> it=entries.iterator();it.hasNext();){
                    Object e=it.next();
                    java.lang.reflect.Field pkg=e.getClass().getDeclaredField("packageName");pkg.setAccessible(true);
                    Object name=pkg.get(e);
                    // Every mod tile (HMG-API, e-ASD, …): the user 2026-12-16 "앱들이 순정 앱 목록에는 안 뜨게". They stay in the ccNC drawer.
                    it.remove();removed++;
                }
            }
            android.util.Log.i("CustomSplitMenu","stock menu tiles removed="+removed);
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitMenu","stock menu tiles kept: "+failure);}
    }
    @Override public void appLoaded(ModContext m, LoadedApp app) {
        if(app==null)return;
        if("com.android.launcher3".equals(app.packageName)||"com.hkmc.system.app.homesetting".equals(app.packageName)){
            // Car 2026-12-16 19:24: "launcher: added 2" after the zygote trim; the menu processes trim their own copy.
            removeStockTiles();
            return;
        }
        if("com.daudio.app.dipo".equals(app.packageName)){
            kr.blackr.split.media.CarPlayControlBridge.install(m,app);
            kr.blackr.split.media.CarPlayCallKeyHook.install(m,app);
            StockNoticeRelay.install(m,app);
            return;
        }
        if("com.hkmc.telematics.service.apps.climate".equals(app.packageName)
                || "com.android.vehiclesettings".equals(app.packageName)
                || "com.android.btsettings".equals(app.packageName)
                || "com.daudio.app.dvrs".equals(app.packageName)
                || "com.google.android.projection.sink".equals(app.packageName)){
            StockNoticeRelay.install(m,app);
            return;
        }
        if("com.mnsoft.navi".equals(app.packageName)){
            NaviVoiceFocus.install(m,app);
            return;
        }
        if(VoiceSkin.PACKAGE.equals(app.packageName)){
            VoiceSkin.install(m,app);
            StockNoticeRelay.install(m,app);
            return;
        }
        if("com.hkmc.bluetooth".equals(app.packageName)){
            StockNoticeRelay.install(m,app);
            try{if(phoneUiProbe==null)phoneUiProbe=new StockPhoneUiProbe(app.context,app.context.getClassLoader());if(m.enabled())phoneUiProbe.start();}catch(Exception ignored){}catch(LinkageError ignored){}
            return;
        }
        if (!"com.mobis.splitscreen.right".equals(app.packageName)) return;
        mod = m; context = app.context;
        VoiceSplitGate.install(m);
        OpenGripShift.install(m);
// probe done (power/stations confirmed 2026-12-16):         try{StockWidgetProbe.install(app.context.getClassLoader());}catch(RuntimeException | LinkageError ignored){}
        if(heightLease==null)heightLease=new PanelHeightLease((WindowManager)context.getSystemService(Context.WINDOW_SERVICE));
        try { Class<?> home=Class.forName("com.mobis.splitscreen.right.SplitScreenHome",false,context.getClassLoader());callGuard=new StockCallGuard(home);phoneEndControl=new StockPhoneEndControl(home); }
        catch(Exception e){callGuard=null;} catch(LinkageError e){callGuard=null;}
        if (ui == null) ui = new Handler(Looper.getMainLooper());
        if(MEDIA_OFF_REPLACEMENT_READY && mediaOffNoticeHook==null){
            mediaOffNoticeHook=MediaOffNoticeHook.create(m,app,ui,()->mediaOffEvidence());
            if(mediaOffNoticeHook!=null && !mediaOffNoticeHook.install(m,app))mediaOffNoticeHook=null;
        }
        try{StockExtraFeed.borrowStockNavi(app.context.getClassLoader());}catch(RuntimeException | LinkageError ignored){}
        try{if(app.context!=null)StockExtraFeed.start(app.context.getApplicationContext()!=null?app.context.getApplicationContext():app.context);}catch(RuntimeException | LinkageError ignored){}
        if(app.context!=null)StockStatusTap.install(app.context.getClassLoader(),app.context.getApplicationContext()!=null?app.context.getApplicationContext():app.context);
        if(!connectedOsdHooked)connectedOsdHooked=ConnectedOsdHook.install(m,app,ui,new ConnectedOsdHook.Target(){
            public boolean wanted(int type){
                StockNoticeHost host=stockNoticeHost;
                if((type!=ConnectedOsdHook.CARPLAY && type!=ConnectedOsdHook.ANDROID_AUTO) || host==null || !noticeCarplay)return false;
                long at=stockNoticeReadyAt,now=SystemClock.elapsedRealtime();
                return at>0 && now>=at && now-at<=700;
            }
            public void show(int type,String name,Runnable fallback){
                StockNoticeHost host=stockNoticeHost;
                if(host==null){fallback.run();return;}
                if(type==ConnectedOsdHook.ANDROID_AUTO){
                    host.showLocal(StockNoticeKind.ANDROID_AUTO_CONNECTED,StockNoticeKind.connectedText(name),false,fallback);
                    return;
                }
                boolean open=carplayAutoOpen;
                host.showLocal(StockNoticeKind.CARPLAY_CONNECTED,StockNoticeKind.connectedText(name),open,fallback);
                if(open)StockNoticeRelay.openCarPlay(context);
            }
            public void cancel(int type){StockNoticeHost host=stockNoticeHost;if((type==ConnectedOsdHook.CARPLAY || type==ConnectedOsdHook.ANDROID_AUTO) && host!=null)host.clearLocal();}
        });
        if(airBlockNotice==null)airBlockNotice=new AirBlockNotice(ui,context,()->airBlockLayout());
        if(airSafetyReceiver==null){
            airSafetyReceiver=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,android.content.Intent i){
                long now=SystemClock.elapsedRealtime(),sent=i.getLongExtra("time",-1);
                airSafetyKnown=i.getBooleanExtra("reverse_known",false)&&sent>=0&&sent<=now&&now-sent<=1000;
                airSafetyReverse=i.getBooleanExtra("reverse",true);
                airSafetyFullscreen=i.getBooleanExtra("fullscreen",true);airSafetyAt=sent;
                if(airBlockNotice!=null)airBlockNotice.validate();
                if(bluetoothNoticeHost!=null)bluetoothNoticeHost.validate();if(stockNoticeHost!=null)stockNoticeHost.validate();
            }};
            try{context.registerReceiver(airSafetyReceiver,new android.content.IntentFilter("dev.blackr.ccnc.shortcuts.AIR_SAFETY_STATUS"),"android.permission.STATUS_BAR_SERVICE",ui);}
            catch(RuntimeException failure){airSafetyReceiver=null;airSafetyKnown=false;}
        }
        if(cameraVisibilityReceiver==null){
            cameraVisibilityReceiver=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,android.content.Intent i){
                long now=SystemClock.elapsedRealtime();
                if(i==null || !i.hasExtra("known") || !i.hasExtra("session") || !i.hasExtra("sequence") || !i.hasExtra("time")
                        || (i.getBooleanExtra("known",false) && !i.hasExtra("visible"))){
                    cameraVisibility.clear();
                }else{
                    cameraVisibility.accept(i.getLongExtra("session",0),i.getLongExtra("sequence",0),
                            i.getLongExtra("time",0),now,i.getBooleanExtra("known",false),i.getBooleanExtra("visible",false));
                }
                if(bluetoothNoticeHost!=null)bluetoothNoticeHost.validate();if(stockNoticeHost!=null)stockNoticeHost.validate();
            }};
            try{context.registerReceiver(cameraVisibilityReceiver,new android.content.IntentFilter("dev.blackr.ccnc.shortcuts.CAMERA_VISIBILITY"),"android.permission.STATUS_BAR_SERVICE",ui);}
            catch(RuntimeException failure){cameraVisibilityReceiver=null;cameraVisibility.clear();}
        }
        if(reverseEvidenceReceiver==null){
            reverseEvidenceReceiver=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,android.content.Intent i){
                long now=SystemClock.elapsedRealtime();
                if(i==null || !i.hasExtra("known") || !i.hasExtra("session") || !i.hasExtra("sequence") || !i.hasExtra("time")
                        || (i.getBooleanExtra("known",false) && !i.hasExtra("reverse"))){reverseEvidence.clear();}
                else reverseEvidence.accept(i.getLongExtra("session",0),i.getLongExtra("sequence",0),
                        i.getLongExtra("time",0),now,i.getBooleanExtra("known",false),i.getBooleanExtra("reverse",false));
                if(bluetoothNoticeHost!=null)bluetoothNoticeHost.validate();if(stockNoticeHost!=null)stockNoticeHost.validate();
            }};
            try{context.registerReceiver(reverseEvidenceReceiver,new android.content.IntentFilter("dev.blackr.ccnc.shortcuts.REVERSE_EVIDENCE"),"android.permission.STATUS_BAR_SERVICE",ui);}
            catch(RuntimeException failure){reverseEvidenceReceiver=null;reverseEvidence.clear();}
        }
        if(airBlockHost==null)airBlockHost=dev.neev.ccnc_media.AppSlotSheet.remoteReceiver(new android.os.ResultReceiver(ui){
            @Override protected void onReceiveResult(int code,Bundle request){airBlockNotice.receive(code,request);}
        });
        if(splitStateObserver==null){
            splitStateObserver=new android.database.ContentObserver(ui){@Override public void onChange(boolean selfChange){
                try{
                    if(Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==1)scanOpeningSoon();
                    else{ui.removeCallbacks(openingScan);ui.removeCallbacks(scan);ui.post(scan);}
                }catch(RuntimeException ignored){ui.removeCallbacks(scan);ui.post(scan);}
            }};
            try{context.getContentResolver().registerContentObserver(Settings.System.getUriFor("split_screen_status"),false,splitStateObserver);}
            catch(RuntimeException ignored){splitStateObserver=null;}
        }
        if(pickerHost==null)pickerHost=dev.neev.ccnc_media.AppSlotSheet.remoteReceiver(new android.os.ResultReceiver(ui){
            @Override protected void onReceiveResult(int code,Bundle request){if(code==1)openApps(request);}
        });
        if(phoneFeed==null)phoneFeed=new StockPhoneFeed(ui,new StockPhoneFeed.Listener(){public void onUpdate(int state,String name,String number,long duration){phoneStateObserved=true;phoneState=kr.blackr.split.core.PhoneState.fromStock(state,name,number,duration);renderPhone();if(bluetoothNoticeHost!=null)bluetoothNoticeHost.validate();if(stockNoticeHost!=null)stockNoticeHost.validate();}});
        phoneFeedReady=phoneFeed.start(context.getClassLoader());
        if (mediaController == null) mediaController=new kr.blackr.split.media.BluetoothMediaController(context,ui,new kr.blackr.split.media.BluetoothMediaController.Listener(){
            public void onBluetoothArtwork(String title,android.graphics.Bitmap image){if(mediaCard!=null)mediaCard.setPanelArtwork(title,image);}
            public void onArtwork(String title,byte[] data){if(mediaCard!=null)mediaCard.setArtwork(title,data);}
            public void onMedia(splitmedia.MediaSnapshot value){railMediaState.update(value.mode,value.playback==splitmedia.MediaSnapshot.Playback.PLAYING?kr.blackr.split.climate.RailMediaState.Playback.PLAYING:value.playback==splitmedia.MediaSnapshot.Playback.PAUSED?kr.blackr.split.climate.RailMediaState.Playback.PAUSED:kr.blackr.split.climate.RailMediaState.Playback.UNKNOWN);if(mediaCard!=null){mediaCard.track(value.title);mediaCard.setTimes(value.positionMs,value.durationMs);}if(mediaCard!=null)mediaCard.render(value.title,value.artist,value.playback==splitmedia.MediaSnapshot.Playback.PLAYING ? kr.blackr.split.media.MediaCard.Playback.PLAYING : value.playback==splitmedia.MediaSnapshot.Playback.PAUSED ? kr.blackr.split.media.MediaCard.Playback.PAUSED : kr.blackr.split.media.MediaCard.Playback.UNKNOWN);refreshMediaActions();}
            public void onSourceMode(int mode,boolean avOff){railMediaState.source(mode,avOff);if(mediaCard!=null)mediaCard.setSourceMode(mode,avOff);refreshMediaActions();}
            public void onUnavailable(){railMediaState.unavailable();if(mediaCard!=null)mediaCard.clear();refreshMediaActions();}
        });
        if (workerThread == null) {
            workerThread = new HandlerThread("custom-split-config"); workerThread.start();
            HandlerThread commands=new HandlerThread("custom-split-climate");commands.start();
            climateWorker=new Handler(commands.getLooper());
            worker = new Handler(workerThread.getLooper());
            prepareBluetoothNotice();worker.post(poll);
            climateHostObserver=new android.database.ContentObserver(worker){@Override public void onChange(boolean selfChange){worker.removeCallbacks(poll);worker.post(poll);}};
            try{context.getContentResolver().registerContentObserver(Uri.withAppendedPath(CONFIG,"climate-host"),false,climateHostObserver);}
            catch(RuntimeException ignored){} // The existing polling path remains available.
        }
        if(bluetoothNoticeHost==null && worker!=null)prepareBluetoothNotice();
        ui.removeCallbacks(scan); ui.post(scan);
    }
    @Override public void onEnabled(ModContext m, boolean enabled) {
        if(!enabled && airBlockNotice!=null)airBlockNotice.clear();
        if(!enabled && bluetoothNoticeHost!=null && ui!=null)ui.post(()->bluetoothNoticeHost.clear());
        if(!enabled && stockNoticeHost!=null && ui!=null)ui.post(()->stockNoticeHost.clear());
        if(!enabled && mediaOffNoticeHook!=null)mediaOffNoticeHook.stop();
        if(phoneUiProbe!=null){if(enabled)phoneUiProbe.start();else phoneUiProbe.stop();}
        if(!enabled && phoneFeed!=null){phoneFeed.stop();phoneFeedReady=false;phoneStateObserved=false;phoneHostWilling=false;phoneState=kr.blackr.split.core.PhoneState.fromStock(0,null,null,-1);}
        else if(enabled && phoneFeed!=null && context!=null)phoneFeedReady=phoneFeed.start(context.getClassLoader());
        if (!enabled && ui != null) ui.post(new Runnable() { public void run() { airNotice.clear(); if(incomingBanner!=null)incomingBanner.clear(); callBannerActive=false; if(projectionOverlay!=null)projectionOverlay.destroy(); closeRailEdge(); detach(); syncMediaController(); }});
    }
    private void prepareBluetoothNotice(){
        if(bluetoothNoticeHost!=null || context==null || ui==null || worker==null)return;
        try {
            int uid=context.getPackageManager().getApplicationInfo("com.android.btsettings",0).uid;
            int airUid;
            try{airUid=context.getPackageManager().getApplicationInfo("com.hkmc.telematics.service.apps.climate",0).uid;}
            catch(android.content.pm.PackageManager.NameNotFoundException missing){airUid=-1;}
            if(bluetoothNoticeReplyWorker==null){
                bluetoothNoticeReplyThread=new HandlerThread("custom-split-bt-reply");
                bluetoothNoticeReplyThread.start();
                bluetoothNoticeReplyWorker=new Handler(bluetoothNoticeReplyThread.getLooper());
            }
            BluetoothConnectionNotice view=new BluetoothConnectionNotice(context,ui,new BluetoothNoticeWindow(context));
            bluetoothNoticeHost=new BluetoothNoticeHost(uid,airUid,ui,bluetoothNoticeReplyWorker,()->bluetoothNoticeEvidence(),view);
            bluetoothNoticeReceiver=dev.neev.ccnc_media.AppSlotSheet.remoteReceiver(bluetoothNoticeHost);
            android.os.ResultReceiver airEndpoint=bluetoothNoticeHost.airEndpoint();
            smartVentNoticeReceiver=airEndpoint==null?null:dev.neev.ccnc_media.AppSlotSheet.remoteReceiver(airEndpoint);
        }catch(Exception | LinkageError ignored){bluetoothNoticeHost=null;bluetoothNoticeReceiver=null;smartVentNoticeReceiver=null;}
        prepareStockNotice();
    }
    /** Relayed stock notices: CarPlay connection, smart ventilation, driver position memory. */
    private void prepareStockNotice(){
        if(stockNoticeHost!=null || context==null || ui==null || bluetoothNoticeReplyWorker==null)return;
        try{
            java.util.EnumMap<StockNoticeKind,Integer> uids=new java.util.EnumMap<StockNoticeKind,Integer>(StockNoticeKind.class);
            for(StockNoticeKind kind:StockNoticeKind.values()){
                try{uids.put(kind,context.getPackageManager().getApplicationInfo(kind.packageName,0).uid);}
                catch(android.content.pm.PackageManager.NameNotFoundException missing){}
            }
            BluetoothConnectionNotice view=new BluetoothConnectionNotice(context,ui,new BluetoothNoticeWindow(context));
            final Context launcher=context;
            stockNoticeHost=new StockNoticeHost(uids,ui,bluetoothNoticeReplyWorker,()->stockNoticeEvidence(),view,
                    ()->StockNoticeRelay.openCarPlay(launcher));
            try{stockNoticeHost.setStore(context,context.getSharedPreferences("custom_split_notice",Context.MODE_PRIVATE));}catch(RuntimeException ignored){}
            stockNoticeReceiver=dev.neev.ccnc_media.AppSlotSheet.remoteReceiver(stockNoticeHost);
        }catch(Exception | LinkageError ignored){stockNoticeHost=null;stockNoticeReceiver=null;}
    }
    /**
     * Gate for relayed stock notices. Unlike the Bluetooth path it does not
     * wait for the theme's reverse/air-safety broadcasts, which the installed
     * theme does not send; the camera window, calls and panel geometry must
     * still be confirmed, otherwise the stock notice is kept.
     */
    private String lastRefusal;
    private BluetoothNoticeHost.State stockNoticeEvidence(){
        try{
            long now=SystemClock.elapsedRealtime();
            boolean phoneIdle=!phoneStateObserved || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.IDLE;
            boolean permitted=active && mod!=null && mod.enabled() && lastConfig>0 && now>=lastConfig && now-lastConfig<=1500
                    && themeStatusKnown && phoneFeedReady && phoneIdle && callGuard!=null && !callGuard.stockRequired()
                    && cameraVisibility.confirmedHidden(now);
            MediaOffNoticeHook.Snapshot snapshot=mediaOffEvidence();
            if(snapshot==null)return null;
            // the user 2026-12-16: a relayed notice always becomes the split popup, on every screen, whether or not
            // the split is open or its config is fresh. Only the reverse camera keeps the stock notice.
            boolean strict=permitted && snapshot.panelHeight>0 && snapshot.railWidth>=0;
            boolean ok=strict || (mod!=null && mod.enabled() && cameraVisibility.confirmedHidden(now));
            if(ok && !strict){
                int height=snapshot.panelHeight==635||snapshot.panelHeight==720?snapshot.panelHeight:635;
                int rail=snapshot.railWidth==76?76:0;
                return new BluetoothNoticeHost.State(true,new BluetoothConnectionNotice.Layout(rail,height,snapshot.rounded,snapshot.light));
            }
            // Car 2026-12-16 20:04: Siri hint declined with permitted=false; say which input refused.
            if(!ok){String why="active="+active+" mod="+(mod!=null&&mod.enabled())+" config="+(lastConfig>0?now-lastConfig:-1)
                    +" theme="+themeStatusKnown+" phoneFeed="+phoneFeedReady+" phoneIdle="+phoneIdle+" callGuard="+(callGuard!=null&&!callGuard.stockRequired())
                    +" cameraHidden="+cameraVisibility.confirmedHidden(now)+" height="+snapshot.panelHeight+" rail="+snapshot.railWidth;
                String key=why.replaceAll("config=\\d+","config="+(now-lastConfig>1500?"stale":"fresh"));
                if(!key.equals(lastRefusal)){lastRefusal=key;android.util.Log.i("CustomSplitNotice","stock evidence refused: "+why);}}else lastRefusal=null;
            return new BluetoothNoticeHost.State(ok,
                    new BluetoothConnectionNotice.Layout(snapshot.railWidth,snapshot.panelHeight,snapshot.rounded,snapshot.light));
        }catch(RuntimeException | LinkageError ignored){return null;}
    }
    private BluetoothNoticeHost.State bluetoothNoticeEvidence(){
        MediaOffNoticeHook.Snapshot snapshot=mediaOffEvidence();
        if(snapshot==null)return null;
        return new BluetoothNoticeHost.State(snapshot.enabled && snapshot.priorityVerified,
                new BluetoothConnectionNotice.Layout(snapshot.railWidth,snapshot.panelHeight,snapshot.rounded,snapshot.light));
    }
    /** UI-thread evidence only; any unavailable input keeps the original OSD. */
    private MediaOffNoticeHook.Snapshot mediaOffEvidence(){
        try {
            long now=SystemClock.elapsedRealtime();
            boolean permitted=MediaOffEvidencePolicy.permitted(active,mod!=null&&mod.enabled(),
                    lastConfig>0&&now>=lastConfig&&now-lastConfig<=1500,themeStatusKnown,
                    phoneFeedReady,phoneStateObserved,phoneState.kind==kr.blackr.split.core.PhoneState.Kind.IDLE,
                    callGuard!=null&&!callGuard.stockRequired(),airSafetyKnown&&now>=airSafetyAt&&now-airSafetyAt<=1000,
                    !airSafetyReverse && reverseEvidence.confirmedForward(now),!airSafetyFullscreen,Boolean.TRUE.equals(navigationForeground),
                    !warmerShowing,climateRequest==0,cameraVisibility.confirmedHidden(now));
            int state=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1);
            int height=-1;
            // The theme's media bar stays only over navigation; elsewhere the card runs to the bottom.
            if(state==0)height=AirCleaningNotice.closedPanelHeight(themeStatusKnown,themeEnabled,mediaBottom && Boolean.TRUE.equals(navigationForeground));
            else if(state==1){
                View root=window("com.mobis.splitscreen.right",2045);
                if(root!=null && root.isShown() && root.getWidth()==644 && (root.getHeight()==635 || root.getHeight()==720)
                        && root.getLayoutParams() instanceof WindowManager.LayoutParams){
                    WindowManager.LayoutParams p=(WindowManager.LayoutParams)root.getLayoutParams();
                    if(p.type==2045 && p.x==1276 && p.y==0 && p.width==644)height=root.getHeight();
                }
            }
            View currentRail=window("CustomSplitClimateRail",0);
            int rightInset=currentRail==null || !currentRail.isShown()?0:
                    currentRail.isAttachedToWindow()&&currentRail.getWidth()==76?76:-1;
            View osd=window("SS_OSD_Window",2046);
            if(height<0 || rightInset<0)permitted=false;
            return new MediaOffNoticeHook.Snapshot(active,permitted,osd,rightInset,height,roundedPanel,lightTheme,panelColor);
        }catch(Exception | LinkageError ignored){return null;}
    }
    /** UI thread. False keeps the old full-panel incoming card. */
    private boolean showIncomingBanner(){
        try{
            MediaOffNoticeHook.Snapshot snapshot=mediaOffEvidence();
            if(snapshot==null || snapshot.panelHeight<=0 || snapshot.railWidth<0)return false;
            Runnable answer=phoneAction(1),reject=phoneAction(2);
            if(answer==null || reject==null)return false;
            if(incomingBanner==null)incomingBanner=new IncomingCallBanner(context,ui,new BluetoothNoticeWindow(context));
            String caller=phonePrivacy==1||!displayedCaller.isEmpty()?displayedCaller:phoneState.caller;
            return incomingBanner.show(new BluetoothConnectionNotice.Layout(snapshot.railWidth,snapshot.panelHeight,snapshot.rounded,snapshot.light),
                    caller,answer,reject);
        }catch(RuntimeException | LinkageError failure){
            if(incomingBanner!=null)incomingBanner.clear();
            return false;
        }
    }
    private void renderPhone(){
        if(phoneCard==null)return;
        kr.blackr.split.phone.PhoneCard.CallState viewState=phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING?kr.blackr.split.phone.PhoneCard.CallState.INCOMING:phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE?kr.blackr.split.phone.PhoneCard.CallState.ACTIVE:kr.blackr.split.phone.PhoneCard.CallState.UNAVAILABLE;
        String elapsed=null;if(phoneState.elapsedMillis>=0){long seconds=phoneState.elapsedMillis/1000;elapsed=String.format(java.util.Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);}
        Runnable reject=viewState==kr.blackr.split.phone.PhoneCard.CallState.ACTIVE?phoneEndAction():phoneAction(2);
        String caller=viewState==kr.blackr.split.phone.PhoneCard.CallState.INCOMING&&(phonePrivacy==1||!displayedCaller.isEmpty())?displayedCaller:phoneState.caller;
        phoneCard.render(viewState,caller,elapsed,phonePrivacy==1,phonePrivacy<0?null:phoneAction(4),phoneAction(1),reject,null,phoneAction(3));
    }
    private Runnable phoneEndAction(){final long targetCall=phoneFeed==null?0:phoneFeed.activeCallToken();if(targetCall==0||phoneEndControl==null||!phoneEndControl.canEnd())return null;return new Runnable(){public void run(){if(worker!=null)worker.post(new Runnable(){public void run(){if(phoneFeed!=null&&phoneFeed.activeCallToken()==targetCall&&phoneEndControl!=null)phoneEndControl.endActiveCall();}});}};}
    private Runnable phoneAction(final int action){final long targetSession=phoneSession;if(targetSession<=0||(phoneCapabilities&(1<<(action-1)))==0)return null;return new Runnable(){public void run(){if(worker==null)return;worker.post(new Runnable(){public void run(){try{Bundle request=new Bundle();request.putInt("action",action);request.putLong("session",targetSession);context.getContentResolver().call(CONFIG,"phone_bridge_command",null,request);}catch(RuntimeException ignored){}}});}};}
    private void postPhoneHeartbeat(){Handler target=worker;if(target==null)return;target.post(new Runnable(){public void run(){try{Bundle beat=new Bundle();beat.putBoolean("ready",phonePanelReady);beat.putBoolean("willing",phoneHostWilling);beat.putLong("session",phoneSession);context.getContentResolver().call(CONFIG,"phone_bridge_panel",null,beat);}catch(RuntimeException ignored){}}});}
    /** Read on the configuration worker, not on the system UI thread. */
    private android.content.ComponentName readForegroundActivity(){
        try{android.app.ActivityManager manager=(android.app.ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);java.util.List<android.app.ActivityManager.RunningTaskInfo> tasks=manager==null?null:manager.getRunningTasks(1);if(tasks==null||tasks.isEmpty()||tasks.get(0).topActivity==null)return null;
            return tasks.get(0).topActivity;
        }catch(RuntimeException e){return null;}
    }
    private Boolean readNewBoot(){
        if(bootStateReady)return null;
        try{java.io.BufferedReader reader=new java.io.BufferedReader(new java.io.FileReader("/proc/sys/kernel/random/boot_id"));String id;try{id=reader.readLine();}finally{reader.close();}
            if(id==null||!id.matches("[0-9a-fA-F-]{36}"))return null;android.content.SharedPreferences prefs=context.getSharedPreferences("custom-split-lifecycle",Context.MODE_PRIVATE);String previous=prefs.getString("boot_id","");
            boolean newBoot=!id.equals(previous)&&(!previous.isEmpty()||SystemClock.elapsedRealtime()<120000);if(!prefs.edit().putString("boot_id",id).commit())return null;return Boolean.valueOf(newBoot);
        }catch(Exception e){return null;}
    }
    private void attach(FrameLayout target) {
        FrameLayout surface = new FrameLayout(context);
        LinearLayout layout = new LinearLayout(context); layout.setOrientation(LinearLayout.VERTICAL);
        surface.addView(layout,new FrameLayout.LayoutParams(-1,-1));
        layout.setBackgroundColor(panelColor);
        title = new TextView(context); title.setTextColor(lightTheme ? 0xfff5f6f4 : -1); title.setTextSize(22); title.setGravity(Gravity.CENTER); title.setVisibility(View.GONE);
        
        stockButton=StockPanelCover.switchButton(context,lightTheme,"순정 화면으로 전환");
        stockButton.setOnClickListener(new View.OnClickListener(){public void onClick(View v){if(cover.showStock() && pager!=null)pager.setVisible(false);}});
        if(showStockButton && !attachingOverlay){
            FrameLayout.LayoutParams buttonAt=new FrameLayout.LayoutParams(60,56,Gravity.TOP|Gravity.RIGHT);
            buttonAt.setMargins(0,14,16,0);
            surface.addView(stockButton,buttonAt);
        }
        status = new TextView(context); status.setTextColor(0xffffca80); status.setTextSize(16); status.setGravity(Gravity.CENTER);
        status.setVisibility(View.GONE); layout.addView(status, new LinearLayout.LayoutParams(-1, 40));
        FrameLayout body = new FrameLayout(context);
        indicator = new LinearLayout(context); indicator.setAlpha(0f); indicatorPage=-1; indicator.setOrientation(LinearLayout.VERTICAL); indicator.setGravity(Gravity.CENTER);
        PageSwipeFrame gesture = new PageSwipeFrame(context); FrameLayout host = new FrameLayout(context);
        gesture.addView(host, new FrameLayout.LayoutParams(-1, -1));body.addView(gesture,new FrameLayout.LayoutParams(-1,-1));
        FrameLayout.LayoutParams dots=new FrameLayout.LayoutParams(8,-2,Gravity.LEFT|Gravity.CENTER_VERTICAL);
        dots.leftMargin=4;body.addView(indicator,dots);
        layout.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        surface.addView(title,new FrameLayout.LayoutParams(-1,48,Gravity.TOP));
        if(showStockButton && !attachingOverlay)stockButton.bringToFront();
        if(mediaPage){
            mediaCard=new kr.blackr.split.media.MediaCard(context,lightTheme,panelColor);
            mediaCard.bindActions(new kr.blackr.split.media.MediaCard.Actions(){
                public void openPlayer(){mediaController.openPlayer();}
                public void skip(boolean forward){mediaController.skip(forward);}
            });
            mediaCard.setToggle(new Runnable(){public void run(){mediaController.toggle();}},false);
            refreshMediaActions();
        }
        pager = new AddonPager(context, host, new AddonPager.Listener() {
            public void onPage(int current,int count,String name) {
                mediaPageVisible=mediaPage && pager!=null && "builtin:media".equals(pager.selectedKey());
                title.setText(name); title.setVisibility(name.isEmpty() ? View.GONE : View.VISIBLE);
                indicator.removeAllViews();
                for (int i=1;i<=count;i++) { View dot=new View(context);
                    android.graphics.drawable.GradientDrawable circle=new android.graphics.drawable.GradientDrawable();
                    circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                    // 2026-12-17: the green dot did not belong to either style; the current page uses the style's accent.
                    boolean paleBg=android.graphics.Color.red(panelColor)*299+android.graphics.Color.green(panelColor)*587+android.graphics.Color.blue(panelColor)*114>145000;
                    // 1.3.0 on the car: the sky blue still read as green on the slate panel; a plain blue now.
                    circle.setColor(i==current?(UiColors.widgetPleos()?0xff35a8ed:paleBg?0xff1f6fd6:0xff4aa3ff):(paleBg?0xff93a4a6:0xff657680));
                    dot.setBackground(circle);
                    LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(6,6);size.setMargins(0,7,0,7);
                    indicator.addView(dot,size); }
                // Dots show only after a page change and fade out 2s later (the user 2026-12-16).
                if(indicatorPage>=0 && current!=indicatorPage)flashIndicator();
                indicatorPage=current;
            }
            public void onStatus(String value) { status.setText(value); status.setVisibility(value.isEmpty() ? View.GONE : View.VISIBLE); }
        });
        // Text colours follow how bright the palette background is, not only the mode.
        boolean phoneLight=(0.299*android.graphics.Color.red(panelColor)+0.587*android.graphics.Color.green(panelColor)+0.114*android.graphics.Color.blue(panelColor))>150;
        phonePanel=new kr.blackr.split.phone.PhoneReplyPanel(context,phoneLight);phoneCard=phonePanel.phone();renderPhone();
        // In-call screen background follows the panel palette (ccNC theme link, the user 2026-12-16).
        try{phoneCard.setBackgroundColor(panelColor);}catch(RuntimeException ignored){}
        phoneOverlay=new kr.blackr.split.phone.PhonePanelOverlay(host,phonePanel,new kr.blackr.split.phone.PhonePanelOverlay.PageLifecycle(){public void setVisible(boolean visible){if(pager!=null)pager.setVisible(visible);}});
        climatePopupCard=createClimateCard();
        climateOverlay=new kr.blackr.split.phone.PhonePanelOverlay(host,climatePopupCard,new kr.blackr.split.phone.PhonePanelOverlay.PageLifecycle(){public void setVisible(boolean visible){if(pager!=null)pager.setVisible(visible);}});
        voiceCard=new kr.blackr.split.voice.VoiceAnswerCard(context,panelColor);voiceCard.render(voiceAnswer);
        voiceCard.setOnClickListener(new View.OnClickListener(){public void onClick(View v){closeVoicePopup(true);}});
        voicePopup=new kr.blackr.split.phone.PhonePanelOverlay(host,voiceCard,new kr.blackr.split.phone.PhonePanelOverlay.PageLifecycle(){public void setVisible(boolean visible){if(pager!=null)pager.setVisible(visible);}});
        if(mediaPage){mediaCard.setTag("media");pager.setExtraPage(mediaCard,"");}
        if(climatePage){
            climateCard=createClimateCard();
            climateCard.setTag("climate");
            pager.addExtraPage(climateCard,"");
        }
        pager.setLightTheme(lightTheme);
        pager.setPanelColor(panelColor);
        pager.setStyle(BluetoothConnectionNotice.WIDGET_CORNER==24?kr.blackr.split.sdk.WidgetProtocol.STYLE_PLEOS:kr.blackr.split.sdk.WidgetProtocol.STYLE_CCNC);
        gesture.setOnPage(new PageSwipeFrame.OnPage() { public boolean onMove(int delta) { if(pager==null || climateRequest!=0 || (climateOverlay!=null&&climateOverlay.isShowing()) || (voicePopup!=null&&voicePopup.isShowing()) || !pager.move(delta))return false;
            String selected=pager.selectedKey();
            if(selected!=null)context.getSharedPreferences("custom_split_pages",0).edit().putString("last_page",selected).apply();
            return true; }});
        if (!cover.attach(target, surface, new StockPanelCover.Listener() { public void close() { cancelClimateRestore();if(projectionOverlay!=null&&projectionOverlay.owns(parent))projectionOverlay.close();else stockClose(); }})) { pager.close(); pager = null; return; }
        parent = target; updatePages();
        android.content.SharedPreferences pages=context.getSharedPreferences("custom_split_pages",0);
        String previousPage=pages.getString("last_page",null);pager.restoreSelection(previousPage);
        pager.setVisible(true);
    }
    private kr.blackr.split.climate.ClimateCard createClimateCard(){
        kr.blackr.split.climate.ClimateCard card=new kr.blackr.split.climate.ClimateCard(context,lightTheme,climateActions(),panelColor);
        card.setPleos(UiColors.widgetPleos());return card;
    }
    private void wakeConfigWorker(){
        final Handler target=worker;
        if(target!=null)target.post(new Runnable(){public void run(){target.removeCallbacks(poll);target.post(poll);}});
    }
    private kr.blackr.split.climate.ClimateCard.Actions climateActions(){
        return new kr.blackr.split.climate.ClimateCard.Actions(){
            public void request(final int action){
                final long session=climateSession,epoch=climateEpoch;
                if(session<=0||climateWorker==null)return;
                climateWorker.post(new Runnable(){public void run(){try{
                    if(epoch!=climateEpoch || session!=climateSession)return;
                    Bundle request=new Bundle();request.putLong("session",session);request.putInt("action",action);
                    Bundle result=context.getContentResolver().call(CONFIG,"climate_bridge_command",null,request);
                    if(result!=null && result.getLong("sequence",0)>0){
                        feedbackEpoch=epoch;feedbackSession=session;
                        climateFeedbackUntil=SystemClock.elapsedRealtime()+1500;
                        climateWorker.removeCallbacks(climateFeedback);climateWorker.post(climateFeedback);
                    }
                }catch(RuntimeException ignored){}}});
            }
        };
    }
    private long climateFeedbackUntil, feedbackEpoch, feedbackSession;
    private final Runnable climateFeedback=new Runnable(){public void run(){
        final long epoch=feedbackEpoch,session=feedbackSession;
        if(epoch!=climateEpoch || session!=climateSession || SystemClock.elapsedRealtime()>=climateFeedbackUntil)return;
        try{
            final Bundle response=context.getContentResolver().call(CONFIG,"climate_bridge_state",null,null);
            if(response!=null && response.getLong("session",0)==session){
                final int[] confirmed=response.getIntArray("state");
                ui.post(new Runnable(){public void run(){
                    if(epoch!=climateEpoch || session!=climateSession)return;
                    if(rail!=null)rail.render(confirmed);
                    if(climateCard!=null)climateCard.render(confirmed);
                    if(climatePopupCard!=null)climatePopupCard.render(confirmed);
                }});
            }
        }catch(RuntimeException ignored){}
        climateWorker.postDelayed(this,100);
    }};
    private kr.blackr.split.climate.ClimateRail panelRail;
    private View panelRailGrip, panelRailGripAnchor;
    private boolean panelRailGripExpanded;
    private long panelRailGripRetryAfter;

    private void removePanelRailGrip(){
        if(panelRailGrip==null){panelRailGripAnchor=null;return;}
        WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        if(removeEdgeView(wm,panelRailGrip)){panelRailGrip=null;panelRailGripAnchor=null;}
    }

    /** A separate top grip controls the rail without changing the split panel. */
    private void updatePanelRailGrip(View root,boolean available,boolean expanded){
        if(!available || root==null || root.getWindowToken()==null){removePanelRailGrip();return;}
        if(panelRailGrip!=null && panelRailGripAnchor==root && panelRailGripExpanded==expanded
                && panelRailGrip.isAttachedToWindow())return;
        removePanelRailGrip();
        // Do not create a second input window if the previous one failed to detach.
        if(panelRailGrip!=null || SystemClock.uptimeMillis()<panelRailGripRetryAfter)return;
        int height=root.getResources().getDisplayMetrics().heightPixels;
        View next=makeEdgeGrip(expanded,false,()->{
            climateRailRestore.cancel();climateRailToken=-1;
            panelRailState.togglePanelRail();
            ui.removeCallbacks(scan);ui.post(scan);
        });
        try {
            addEdgeWindow(next,"CustomSplitClimatePanelGrip",32,height*28/100,
                    expanded?kr.blackr.split.climate.ClimateRail.WIDTH:0,0,root);
            panelRailGrip=next;panelRailGripAnchor=root;panelRailGripExpanded=expanded;
            panelRailGripRetryAfter=0;
        } catch(RuntimeException unavailable) {
            // A grip failure must not remove or close the user's widget.
            if(!removeEdgeView((WindowManager)context.getSystemService(Context.WINDOW_SERVICE),next)){
                panelRailGrip=next;panelRailGripAnchor=root;panelRailGripExpanded=expanded;
            }
            panelRailGripRetryAfter=SystemClock.uptimeMillis()+2000;
            android.util.Log.w("CustomSplitMedia","Panel climate grip unavailable",unavailable);
        }
    }
    private void removePanelRail(){
        if(panelRail==null)return;
        try{((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).removeViewImmediate(panelRail);}
        catch(IllegalArgumentException alreadyRemoved){}
        if(rail==panelRail)rail=null;
        panelRail=null;
        cover.reserveRight(0);
    }
    private void updatePanelRail(View root, View panel, boolean show){
        if(!show){removePanelRail();return;}
        if(panelRail!=null && panelRail.getWindowToken()!=null)return;
        removePanelRail();
        int width=kr.blackr.split.climate.ClimateRail.WIDTH;
        int height=panel.getResources().getDisplayMetrics().heightPixels;
        WindowManager.LayoutParams params=new WindowManager.LayoutParams(width,
                railCoversFooter?height:Math.min(height,PanelHeightLease.BAR_TOP),
                WindowManager.LayoutParams.TYPE_APPLICATION_SUB_PANEL,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.graphics.PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.RIGHT;
        params.token=root.getWindowToken();
        params.setTitle("CustomSplitClimateRail");
        kr.blackr.split.climate.ClimateRail next=new kr.blackr.split.climate.ClimateRail(context,climateActions());
        next.setMediaToggle(()->{if(mediaController!=null)mediaController.toggle();});
        next.setMediaPlayback(railMediaState.playback());
        next.setAppsAction(this::openRailApps);
        next.setOrder(seatCycle);
        next.setWheelVisible(railItems!=null || showWheel);
        next.setItems(railItems);
        ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).addView(next,params);
        panelRail=next;
        rail=next;
        cover.reserveRight(width);
    }
    private StockGripInputLease stockGripLease;
    private boolean edgeRestorePending;
    private long climateGripVisibleUntil;
    private boolean stockGripPositionValid(View anchor){
        int[] location=new int[2];anchor.getLocationOnScreen(location);
        android.util.DisplayMetrics display=new android.util.DisplayMetrics();
        ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(display);
        return StockGripGeometry.atRightEdge(display.widthPixels,display.heightPixels,location[0],location[1],anchor.getWidth(),anchor.getHeight());
    }
    private boolean stockGripPositionMatches(View anchor){
        if(widgetGripWindow==null || !(widgetGripWindow.getLayoutParams() instanceof WindowManager.LayoutParams))return false;
        int[] location=new int[2];anchor.getLocationOnScreen(location);
        return ((WindowManager.LayoutParams)widgetGripWindow.getLayoutParams()).y==location[1];
    }
    private boolean closeRailEdge() {
        if(stockGripLease!=null){if(!stockGripLease.release()){edgeRestorePending=true;return false;}stockGripLease=null;}
        if(edgeWindow==null && widgetGripWindow==null && standaloneRail==null){edgeAnchor=null;edgeExpanded=false;edgeRestorePending=false;return true;}
        WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        if(!removeEdgeView(wm,edgeWindow)){edgeRestorePending=true;return false;}edgeWindow=null;
        if(!removeEdgeView(wm,widgetGripWindow)){edgeRestorePending=true;return false;}widgetGripWindow=null;
        if(!removeEdgeView(wm,standaloneRail)){edgeRestorePending=true;return false;}
        if(rail==standaloneRail)rail=null;standaloneRail=null;
        edgeExpanded=false;edgeAnchor=null;edgeRestorePending=false;
        return true;
    }
    private static boolean removeEdgeView(WindowManager wm,View view){
        if(view==null)return true;
        try{wm.removeViewImmediate(view);return true;}
        catch(RuntimeException failure){return !view.isAttachedToWindow();}
    }
    private void addEdgeWindow(View view,String title,int width,int height,int right,int top,View panel){
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(width,height,panel==null?2026:WindowManager.LayoutParams.TYPE_APPLICATION_SUB_PANEL,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            |WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,android.graphics.PixelFormat.TRANSLUCENT);
        if(panel!=null)p.token=panel.getWindowToken();
        p.gravity=Gravity.TOP|Gravity.RIGHT;p.x=right;p.y=top;p.setTitle(title);
        ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).addView(view,p);
    }
    private FrameLayout makeEdgeGrip(final boolean expanded,boolean widget,final Runnable toggle){
        final FrameLayout grip=new FrameLayout(context);
        grip.setContentDescription(widget?"분할 위젯 열기":expanded?"공조바 닫기":"공조바 열기");
        View line=new View(context);
        android.graphics.drawable.GradientDrawable lineShape=new android.graphics.drawable.GradientDrawable();
        lineShape.setColor(0xffcdd3d6);
        lineShape.setCornerRadius(3);
        line.setBackground(lineShape);
        FrameLayout.LayoutParams lineParams=new FrameLayout.LayoutParams(6,widget?146:50,widget?Gravity.RIGHT|Gravity.CENTER_VERTICAL:Gravity.CENTER);
        if(widget)lineParams.rightMargin=7;
        grip.addView(line,lineParams);
        final Runnable fade=()->line.animate().alpha(0f).setDuration(160).start();
        grip.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){
                long now=SystemClock.uptimeMillis();
                if(!widget && climateGripVisibleUntil==0)climateGripVisibleUntil=now+2000;
                long delay=widget?2000:climateGripVisibleUntil-now;
                if(delay<=0)line.setAlpha(0f);else v.postDelayed(fade,delay);
            }
            public void onViewDetachedFromWindow(View v){v.removeCallbacks(fade);line.animate().cancel();}
        });
        grip.setOnClickListener(v->toggle.run());
        grip.setOnTouchListener(new View.OnTouchListener(){
            float startX,startY;
            public boolean onTouch(View v,MotionEvent event){
                switch(event.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:
                        startX=event.getRawX();startY=event.getRawY();
                        if(!widget)climateGripVisibleUntil=SystemClock.uptimeMillis()+2000;
                        line.animate().cancel();line.setAlpha(1f);v.removeCallbacks(fade);return true;
                    case MotionEvent.ACTION_UP:
                        float dx=event.getRawX()-startX,dy=event.getRawY()-startY;
                        if(!widget)climateGripVisibleUntil=SystemClock.uptimeMillis()+2000;
                        if((Math.abs(dx)<10 && Math.abs(dy)<10) || (Math.abs(dx)>Math.abs(dy) && (expanded?dx>24:dx< -24)))v.performClick();
                        if(v.isAttachedToWindow())v.postDelayed(fade,2000);
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        if(!widget)climateGripVisibleUntil=SystemClock.uptimeMillis()+2000;
                        v.postDelayed(fade,2000);return true;
                    default:return true;
                }
            }
        });
        return grip;
    }
    private void showRailEdge(final View anchor,final boolean expanded,final boolean panelOpen){
        if(edgeRestorePending&&!closeRailEdge())return;
        boolean keepWidgetGrip=!panelOpen && anchor==edgeAnchor && widgetGripWindow!=null && stockGripLease!=null && stockGripLease.acquired();
        if(keepWidgetGrip){
            try{
                WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
                if(edgeWindow!=null){wm.removeViewImmediate(edgeWindow);edgeWindow=null;}
                if(standaloneRail!=null){
                    wm.removeViewImmediate(standaloneRail);
                    if(rail==standaloneRail)rail=null;
                    standaloneRail=null;
                }
            }catch(RuntimeException unavailable){closeRailEdge();android.util.Log.w("CustomSplitMedia","Edge windows unavailable",unavailable);return;}
        }else if(!closeRailEdge())return;
        edgeAnchor=anchor;edgeExpanded=expanded;
        int screenHeight=anchor.getResources().getDisplayMetrics().heightPixels;
        int topHeight=screenHeight*28/100;
        int railWidth=expanded?kr.blackr.split.climate.ClimateRail.WIDTH:0;
        int[] stockLocation=new int[2];anchor.getLocationOnScreen(stockLocation);
        android.util.DisplayMetrics display=new android.util.DisplayMetrics();
        ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(display);
        int stockRight=StockGripGeometry.right(display.widthPixels,stockLocation[0],anchor.getWidth(),railWidth);
        int gripWidth=StockGripGeometry.width(expanded);
        try{
            if(expanded && !panelOpen){
                rail=new kr.blackr.split.climate.ClimateRail(context,climateActions());
                rail.setMediaToggle(()->{if(mediaController!=null)mediaController.toggle();});
                rail.setMediaPlayback(railMediaState.playback());
                rail.setAppsAction(this::openRailApps);
                rail.setOrder(seatCycle);rail.setWheelVisible(railItems!=null || showWheel);rail.setItems(railItems);
                standaloneRail=rail;
                addEdgeWindow(rail,"CustomSplitClimateRail",railWidth,railCoversFooter?screenHeight:Math.min(screenHeight,PanelHeightLease.BAR_TOP),0,0,null);
            }
            edgeWindow=makeEdgeGrip(expanded,false,()->{climateRailRestore.cancel();climateRailToken=-1;railRequested=!expanded;showRailEdge(anchor,railRequested,panelOpen);});
            addEdgeWindow(edgeWindow,"CustomSplitClimateTopGrip",32,topHeight,railWidth,0,panelOpen?anchor:null);
            if(!panelOpen){
                if(keepWidgetGrip){
                    WindowManager.LayoutParams params=(WindowManager.LayoutParams)widgetGripWindow.getLayoutParams();
                    params.x=stockRight;params.y=stockLocation[1];params.width=gripWidth;params.height=192;
                    ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).updateViewLayout(widgetGripWindow,params);
                }else{
                    widgetGripWindow=makeEdgeGrip(false,true,()->{cancelClimateRestore();stockClose();});
                    addEdgeWindow(widgetGripWindow,"CustomSplitWidgetCenterGrip",gripWidth,192,stockRight,stockLocation[1],null);
                    if(!(anchor instanceof FrameLayout)||anchor.getWidth()!=80||anchor.getHeight()!=192)throw new IllegalStateException("unexpected stock grip");
                    FrameLayout stock=(FrameLayout)anchor;
                    if(stock.getChildCount()<2||!(stock.getChildAt(0) instanceof android.widget.ImageButton)||!(stock.getChildAt(1) instanceof android.widget.ImageButton))throw new IllegalStateException("unexpected stock grip buttons");
                    stockGripLease=new StockGripInputLease(new StockGripInputLease.Target(){
                        private WindowManager.LayoutParams params(){return (WindowManager.LayoutParams)anchor.getLayoutParams();}
                        public boolean valid(){if(!(anchor.getLayoutParams() instanceof WindowManager.LayoutParams))return false;WindowManager.LayoutParams p=params();return p.type==2026&&p.getTitle()!=null&&"SS_Button_Window".contentEquals(p.getTitle());}
                        public boolean attached(){return anchor.isAttachedToWindow();}
                        public float alpha(){return anchor.getAlpha();}
                        public void alpha(float value){anchor.setAlpha(value);}
                    });
                    if(!stockGripLease.acquire()){
                        if(stockGripLease.pending()){edgeRestorePending=true;return;}
                        stockGripLease=null;throw new IllegalStateException("stock grip takeover failed");
                    }
                }
            }
        }catch(RuntimeException unavailable){closeRailEdge();android.util.Log.w("CustomSplitMedia","Edge windows unavailable",unavailable);}
    }
    private void closeClimatePopup(boolean restorePanel){
        climateRequest=0;
        if(restorePanel)climateRailRestore.closeRequested(climateRailToken,SystemClock.uptimeMillis());
        else {climateRailRestore.cancel();climateRailToken=-1;}
        final kr.blackr.split.climate.ClimateCard closingCard=climatePopupCard;
        final boolean showing=closingCard!=null&&climateOverlay!=null&&climateOverlay.isShowing();
        climateClosingOwnedCover=restorePanel&&showing
                &&(climatePanelOwnership.ownsPanel()||climatePanelOwnership.openingPending());
        if(climateClosingOwnedCover){closingCard.animate().cancel();closingCard.setTranslationX(0);}
        final boolean animated=restorePanel&&showing&&!climateClosingOwnedCover;
        final long closeToken=climatePanelOwnership.requestClose(SystemClock.uptimeMillis(),restorePanel,animated);
        android.util.Log.i("SplitClimatePopup","close requested owned="+climatePanelOwnership.ownsPanel()+" restore="+restorePanel+" animated="+animated);
        Runnable finish=new ClimatePopupFinish(this,closingCard,closeToken);
        if(animated){
            // Animator callbacks can be cancelled by detach or a competing transition.
            // The token also prevents an older timeout from closing a newer popup.
            ui.postDelayed(finish,300);
            try{closingCard.animate().translationX(closingCard.getWidth()).setDuration(250).withEndAction(finish).start();}
            catch(RuntimeException | LinkageError unavailable){finish.run();}
        }else finish.run();
    }
    /** Slide the answer away; close the panel again only when the pop-up opened it. */
    private void closeVoicePopup(final boolean restorePanel){
        final kr.blackr.split.voice.VoiceAnswerCard card=voiceCard;final kr.blackr.split.phone.PhonePanelOverlay popup=voicePopup;
        if(card==null||popup==null||!popup.isShowing()){voiceShownAt=0;voiceOwnsPanel=false;voiceClosing=false;return;}
        voiceClosing=true;voiceAnswerAt=0;
        final boolean closePanel=restorePanel&&voiceOwnsPanel;
        android.util.Log.i("CustomSplitVoice","answer popup closing closePanel="+closePanel);
        final Runnable finish=new Runnable(){boolean done;public void run(){
            if(done)return;done=true;
            if(voicePopup==popup){popup.hide();card.setTranslationX(0);}
            voiceShownAt=0;voiceOwnsPanel=false;voiceClosing=false;
            if(closePanel&&Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==1)stockClose();
        }};
        ui.postDelayed(finish,300);
        try{card.animate().translationX(card.getWidth()).setDuration(250).withEndAction(finish).start();}
        catch(RuntimeException | LinkageError unavailable){finish.run();}
    }
    void finishClimatePopup(kr.blackr.split.climate.ClimateCard closingCard,long closeToken){
        if(climateRequest!=0 || !climatePanelOwnership.finishClose(closeToken,SystemClock.uptimeMillis()))return;
        android.util.Log.i("SplitClimatePopup","close completion owned="+climatePanelOwnership.ownsPanel());
        climateShownRequest=0;
        wakeConfigWorker();
        if(closingCard==climatePopupCard){
            if(climateOverlay!=null&&!climateClosingOwnedCover)climateOverlay.hide();
            if(closingCard!=null)closingCard.setTranslationX(0);
        }
    }
    private void updateReservation(View root){
        if(!themeEnabled||!mediaBottom||cover.showingStock()){releaseReservation();return;}
        if(!geometryPreparing){geometryPreparing=true;postHeartbeat();}
        if(reservedRoot!=null && reservedRoot!=root){releaseReservation();if(reservedRoot!=null)return;}
        if(reservedRoot==null){geometrySafe=false;if(heightLease.acquire(root,PanelHeightLease.BAR_TOP))reservedRoot=root;return;}
        int[] location=new int[2];root.getLocationOnScreen(location);
        boolean safe=root.isShown() && location[0]==1276 && location[1]==0 && root.getWidth()==644 && root.getHeight()==PanelHeightLease.BAR_TOP;
        if(safe!=geometrySafe){geometrySafe=safe;postHeartbeat();}
        if(!geometrySafe){ViewGroup.LayoutParams raw=root.getLayoutParams();
            if(!(raw instanceof WindowManager.LayoutParams) || ((WindowManager.LayoutParams)raw).height!=PanelHeightLease.BAR_TOP)releaseReservation();}
    }
    private void postHeartbeat(){
        if(worker==null)return;
        worker.post(new Runnable(){public void run(){try{Bundle beat=new Bundle();beat.putBoolean("active",geometrySafe);beat.putBoolean("preparing",geometryPreparing);beat.putInt("rail_width",visibleRailWidth);beat.putBoolean("rail_shown",railIsShown);context.getContentResolver().call(CONFIG,"theme_bar_heartbeat",null,beat);}catch(RuntimeException ignored){}}});
    }
    private void releaseReservation(){
        boolean hadState=geometrySafe||geometryPreparing; geometrySafe=false;geometryPreparing=false;
        if(hadState)postHeartbeat();
        if(reservedRoot!=null && heightLease.release())reservedRoot=null;
        else if(reservedRoot!=null && (!(reservedRoot.getLayoutParams() instanceof WindowManager.LayoutParams) || ((WindowManager.LayoutParams)reservedRoot.getLayoutParams()).height!=PanelHeightLease.BAR_TOP))reservedRoot=null;
    }
    private ArrayList<String> shownKeys = new ArrayList<String>();
    private void updatePages() {
        if (pager == null || shownKeys.equals(keys)) return;
        List<AddonDiscovery.Addon> found = AddonDiscovery.find(context), selected = new ArrayList<AddonDiscovery.Addon>();
        for (String key : keys) {
            for (AddonDiscovery.Addon addon : found) if (key.equals(addon.key())) selected.add(addon);
        }
        pager.setPagesWithOrder(selected,keys);shownKeys = new ArrayList<String>(keys);
    }
    private ProjectionOverlay.Port projectionPort(){
        return new ProjectionOverlay.Port(){
            public View makeGrip(Runnable open){return makeEdgeGrip(false,true,open);}
            public View makeRail(){
                if(!railEnabled)return null;
                kr.blackr.split.climate.ClimateRail next=new kr.blackr.split.climate.ClimateRail(context,climateActions());
                next.setMediaToggle(()->{if(mediaController!=null)mediaController.toggle();});
                next.setMediaPlayback(railMediaState.playback());
                next.setAppsAction(StockPanelEntry.this::openRailApps);
                next.setOrder(seatCycle);next.setWheelVisible(railItems!=null || showWheel);next.setItems(railItems);
                if(rail==null)rail=next;
                return next;
            }
            public void onOpened(FrameLayout panel){
                detach();
                attachingOverlay=true;
                try{attach(panel);}finally{attachingOverlay=false;}
            }
            public void onClosed(){
                if(projectionOverlay!=null && projectionOverlay.owns(parent))detach();
                if(rail!=null && !rail.isAttachedToWindow())rail=null;
            }
        };
    }
    private void detach() {
        climateClosingOwnedCover=false;
        if(!railAppsDialog)dismissApps();
        removePanelRailGrip();
        removePanelRail();
        if(parent!=null)climateEpoch++;
        if(climateRequest==0 && climatePanelOwnership.ownsPanel())climatePanelOwnership.popupClosed(SystemClock.uptimeMillis());
        if(climateShownRequest!=0){climateShownRequest=0;wakeConfigWorker();}
        if(phonePanelReady){phonePanelReady=false;postPhoneHeartbeat();}
        releaseReservation();
        if(phoneOverlay!=null){phoneOverlay.close();phoneOverlay=null;}
        if(climateOverlay!=null){climateOverlay.close();climateOverlay=null;}
        climatePopupCard=null;
        // The panel itself closed (user or stock): the answer pop-up ends with it.
        if(voicePopup!=null){voicePopup.close();voicePopup=null;}
        // The answer card window is not part of the panel: it stays through a panel detach (car 2026-12-18 15:05,
        // the card came up and was gone at once because the panel is re-attached during voice recognition).
        if(voiceShownAt!=0){voiceShownAt=0;voiceOwnsPanel=false;}
        voiceCard=null;voiceClosing=false;
        if(phonePanel!=null){phonePanel.close();phonePanel=null;}
        mediaCard=null;phoneCard=null;climateCard=null;mediaPageVisible=false;
        if (pager != null) { pager.close(); pager = null; }
        cover.release(); parent = null; indicator = null; title = null; status = null;stockButton=null;shownKeys.clear();
    }
    private boolean stockClose() {
        return stockClose(null);
    }
    private boolean stockClose(boolean[] dispatched) {
        try {
            View root = window("SS_Button_Window", 2026);
            if (!(root instanceof ViewGroup)) return false;
            ViewGroup group = (ViewGroup) root;
            for (int i=0;i<Math.min(2,group.getChildCount());i++) {
                View target=group.getChildAt(i);
                if (!(target instanceof android.widget.ImageButton) || !target.isShown()) continue;
                long now=SystemClock.uptimeMillis();float x=target.getWidth()/2f,y=target.getHeight()/2f;
                MotionEvent down=MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,x,y,0), up=MotionEvent.obtain(now,now+30,MotionEvent.ACTION_UP,x,y,0);
                try { boolean opening=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==0;boolean handled=target.dispatchTouchEvent(down);boolean result=target.dispatchTouchEvent(up)&&handled;if(dispatched!=null)dispatched[0]=true;if(opening && (result || dispatched!=null))scanOpeningSoon();return result; } finally { down.recycle();up.recycle(); }
            }
        } catch (ReflectiveOperationException ignored) { } catch (RuntimeException ignored) { }
        return false;
    }
    /** Banner layout when the outside-air notice may show as its own window (split open or closed); null keeps stock. */
    private BluetoothConnectionNotice.Layout airBlockLayout(){
        try{
            long now=SystemClock.elapsedRealtime();
            if(!airSafetyKnown||airSafetyReverse||!reverseEvidence.confirmedForward(now)||airSafetyFullscreen||now<airSafetyAt||now-airSafetyAt>1000
                    ||!canShowApps())return null;
            BluetoothNoticeHost.State state=stockNoticeEvidence();
            return state!=null && state.permitted && state.layout!=null && state.layout.valid()?state.layout:null;
        }catch(RuntimeException | LinkageError ignored){return null;}
    }
    private ViewGroup airBlockAnchor(){
        try{
            long now=SystemClock.elapsedRealtime();
            if(!airSafetyKnown||airSafetyReverse||!reverseEvidence.confirmedForward(now)||airSafetyFullscreen||now<airSafetyAt||now-airSafetyAt>1000
                    ||!canShowApps() || now-lastConfig>1500
                    || Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)!=1)return null;
            View root=window("com.mobis.splitscreen.right",2045);
            if(!(root instanceof ViewGroup)||!root.isShown()||!root.isAttachedToWindow()
                    ||root.getWidth()<180||root.getWidth()>720)return null;
            int[] position=new int[2];root.getLocationOnScreen(position);
            if(position[0]<1000||position[0]+root.getWidth()>1920)return null;
            return (ViewGroup)root;
        }catch(Exception ignored){return null;}catch(LinkageError ignored){return null;}
    }
    static final long STOCK_VOICE_GRACE_MS=1200;
    private final java.util.Map<View,float[]> voiceCovered=new java.util.HashMap<View,float[]>();
    private void stockVoiceCover(boolean hide){
        if(hide==!voiceCovered.isEmpty())return;
        WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        if(!hide){
            for(java.util.Map.Entry<View,float[]> e:voiceCovered.entrySet()){
                View v=e.getKey();
                try{if(v.getParent()==null||!(v.getLayoutParams() instanceof WindowManager.LayoutParams))continue;
                    WindowManager.LayoutParams p=(WindowManager.LayoutParams)v.getLayoutParams();
                    p.alpha=e.getValue()[0];if(e.getValue()[1]==0)p.flags&=~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                    wm.updateViewLayout(v,p);}catch(RuntimeException ignored){}
            }
            voiceCovered.clear();android.util.Log.i("CustomSplitVoice","split back over the map");return;
        }
        java.util.ArrayList<View> views=new java.util.ArrayList<View>();
        try{View panel=window("com.mobis.splitscreen.right",2045);if(panel!=null)views.add(panel);}catch(ReflectiveOperationException | RuntimeException ignored){}
        try{View button=window("SS_Button_Window",2026);if(button!=null)views.add(button);}catch(ReflectiveOperationException | RuntimeException ignored){}
        if(widgetGripWindow!=null)views.add(widgetGripWindow);if(edgeWindow!=null)views.add(edgeWindow);if(standaloneRail!=null)views.add(standaloneRail);
        for(View v:views){
            try{if(v.getParent()==null||!(v.getLayoutParams() instanceof WindowManager.LayoutParams))continue;
                WindowManager.LayoutParams p=(WindowManager.LayoutParams)v.getLayoutParams();
                voiceCovered.put(v,new float[]{p.alpha,(p.flags&WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)!=0?1:0});
                p.alpha=0f;p.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;wm.updateViewLayout(v,p);}catch(RuntimeException ignored){}
        }
        if(voiceCovered.isEmpty())voiceCovered.put(new View(context),new float[]{1,0});
        android.util.Log.i("CustomSplitVoice","split see-through for the stock voice screen ("+views.size()+" windows)");
    }
    private static View window(String title,int type) throws ReflectiveOperationException {
        Class<?> cls=Class.forName("android.view.WindowManagerGlobal");Object global=cls.getMethod("getInstance").invoke(null);
        Field field=cls.getDeclaredField("mViews");field.setAccessible(true);Object views=field.get(global);
        int count=views instanceof List ? ((List<?>)views).size() : Array.getLength(views);
        for(int i=0;i<count;i++) {
            Object item=views instanceof List ? ((List<?>)views).get(i) : Array.get(views,i);
            if (!(item instanceof View)) continue;
            View v=(View)item;ViewGroup.LayoutParams p=v.getLayoutParams();
            if (p instanceof WindowManager.LayoutParams) {
                WindowManager.LayoutParams w=(WindowManager.LayoutParams)p;
                if (title.contentEquals(w.getTitle()) || (type==2045 && w.type==type && v.getWidth()>0)) return v;
            }
        }
        return null;
    }
}
