import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc;
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction22c;
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction31i;
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction35c;
import com.android.tools.smali.dexlib2.iface.reference.FieldReference;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21ih;
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference;
import com.android.tools.smali.dexlib2.writer.io.FileDataStore;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.File;
import java.util.*;

/**
 * ccNC / Pleos style switch on the installed 1.0.5 DEX.
 * 1. Corner literals become UiStyle.radius()/smallRadius() calls (10 px ccNC, 24/14 px Pleos).
 * 2. Every Configuration.uiMode read is passed through UiStyle.uiMode(int) (shared black/white/auto mode).
 * 3. AppSlotSheet and its inner classes are replaced; UiStyle is added.
 * Every other class must stay identical after canonical re-encoding.
 */
public final class StylePatch {
    static final String STYLE = "Ldev/neev/ccnc_media/UiStyle;";
    static final String SHEET = "Ldev/neev/ccnc_media/AppSlotSheet";
    // 4. The bottom bar's render-mode check goes through NavResume (stale mode after voice recognition).
    static final String RESUME = "Ldev/neev/ccnc_media/NavResume;";
    static final String POLL = "Ldev/neev/ccnc_media/NavigationHooks$11;";
    static final String RENDER = "Ldev/neev/ccnc_media/NavigationRenderMode;";
    static int retargetHits;
    // The bar hold used for the seat popup also covers voice recognition.
    static final String WARMER = "Ldev/neev/ccnc_media/WarmerBar;";
    static final Set<String> HOLD_SITES=new HashSet<>(Arrays.asList("Ldev/neev/ccnc_media/NavigationLifecycle$1;","Ldev/neev/ccnc_media/BottomMediaView$17;"));
    static int holdHits;
    static boolean warmerCheck(Instruction i){
        if(i.getOpcode()!=Opcode.INVOKE_STATIC)return false;
        MethodReference r=(MethodReference)((ReferenceInstruction)i).getReference();
        return r.getDefiningClass().equals(WARMER)&&r.getName().equals("warmer");
    }
    static boolean renderCheck(Instruction i){
        if(i.getOpcode()!=Opcode.INVOKE_STATIC)return false;
        MethodReference r=(MethodReference)((ReferenceInstruction)i).getReference();
        return r.getDefiningClass().equals(RENDER)&&r.getName().equals("observedNormalMapCandidate");
    }
    static final class Site {
        final String type, method, call; final float from; final String next; final int expected; int hits;
        Site(String type,String method,float from,String next,String call,int expected){this.type=type;this.method=method;this.from=from;this.next=next;this.call=call;this.expected=expected;}
    }
    static final Site[] SITES = {
        new Site("Ldev/neev/ccnc_media/VolumePanelHook$Panel;","onDraw",20f,"mul-float","volumeRadius",1),
        new Site("Ldev/neev/ccnc_media/GuideOverlay;","update",8f,"setCornerRadius","smallRadius",1),
        new Site("Ldev/neev/ccnc_media/RouteBarView;","<init>",10f,"setCornerRadius","radius",1),
        new Site("Ldev/neev/ccnc_media/RouteBarView$PointKey;","onDraw",10f,"drawRoundRect","radius",1),
    };
    static final Map<String,Integer> UI_MODE=new HashMap<>();
    static{
        UI_MODE.put("Ldev/neev/edge/EdgeHandle;",1);
        // GlobalMediaNotice is replaced from source, which already calls UiStyle.uiMode (2026-12-16).
        UI_MODE.put("Ldev/neev/ccnc_media/VolumePanelHook$Panel;",2);
        UI_MODE.put("Ldev/neev/ccnc_media/BottomMediaView;",1);
        UI_MODE.put("Ldev/neev/ccnc_media/GuideOverlay;",1);
        UI_MODE.put("Ldev/neev/ccnc_media/AppSlot;",1);
        UI_MODE.put("Ldev/neev/ccnc_media/StockMapButtons$Key;",1);
        UI_MODE.put("Ldev/neev/ccnc_media/ArrivalInfoOverlay$Display;",1);
    }
    static final Map<String,Integer> uiModeHits=new HashMap<>();
    // ccNC / 5W colors that become the Pleos palette (UiStyle.color) in these classes.
    static final Set<Integer> COLORS=new HashSet<>(Arrays.asList(0xff24282d,0xff292a2b,0xff45545f,0xffe1deda,0xfff1f5f8,0xff212b2e,
        0xff8edcf4,0xff155575,0xff17617a,0xff63d6f6,0xff82929a,0xff72869a,0xff303941,0xffe7e9ea,0xff303a42,0xffe4e8ea,0xff79878d,0xff91a0a8));
    static final Map<String,Integer> COLOR_SITES=new HashMap<>();
    static{
        // Volume window keeps its own ccNC colors in every style (the user 2026-12-16: "색깔 돌려줘").
        COLOR_SITES.put("Ldev/neev/ccnc_media/StockMapButtons$Key;",2);
        COLOR_SITES.put("Ldev/neev/ccnc_media/GuideOverlay;",4);
    }
    static final Map<String,Integer> colorHits=new HashMap<>();
    static boolean colorConst(String type,Instruction i){
        return COLOR_SITES.containsKey(type)&&i.getOpcode()==Opcode.CONST&&COLORS.contains(((Instruction31i)i).getNarrowLiteral());
    }
    static boolean uiModeRead(Instruction i){
        if(i.getOpcode()!=Opcode.IGET)return false;
        FieldReference f=(FieldReference)((ReferenceInstruction)i).getReference();
        return f.getDefiningClass().equals("Landroid/content/res/Configuration;")&&f.getName().equals("uiMode");
    }
    static boolean sheet(String type){return type.equals(SHEET+";")||type.startsWith(SHEET+"$");}
    /** The media notice waits for Melon/Genie art (2026-12-16); the class and its inner classes are replaced. */
    static final String NOTICE="Ldev/neev/ccnc_media/GlobalMediaNotice";
    static boolean notice(String type){return type.equals(NOTICE+";")||type.startsWith(NOTICE+"$");}
    static boolean nextMatches(Instruction next,String expected){
        if(next==null)return false;
        if(expected.equals("mul-float"))return next.getOpcode()==Opcode.MUL_FLOAT;
        if(!(next instanceof ReferenceInstruction))return false;
        Object ref=((ReferenceInstruction)next).getReference();
        return ref instanceof MethodReference && expected.equals(((MethodReference)ref).getName());
    }
    /**
     * The media notice inside navigation screens that hide the bar (TransientNotice) was 515 px wide and started
     * 519 px from the right; the bar's own media area is 470 px (the user 2026-12-18: it stuck out to the left).
     */
    static final String TRANSIENT="Ldev/neev/ccnc_media/TransientNotice;";
    static int noticeWidthHits,noticeLeftHits;
    static boolean noticeWidth(Instruction i){return i.getOpcode()==Opcode.CONST_16&&((com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21s)i).getNarrowLiteral()==515;}
    static boolean noticeLeft(Instruction i){return i.getOpcode()==Opcode.ADD_INT_LIT16&&((com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction22s)i).getNarrowLiteral()==-519;}
    static Method patch(ClassDef cls,Method m){
        List<Site> sites=new ArrayList<>();
        for(Site s:SITES)if(s.type.equals(cls.getType())&&s.method.equals(m.getName()))sites.add(s);
        if(m.getImplementation()==null)return m;
        boolean reads=false;for(Instruction i:m.getImplementation().getInstructions())if(uiModeRead(i))reads=true;
        if(cls.getType().equals(POLL))for(Instruction i:m.getImplementation().getInstructions())if(renderCheck(i))reads=true;
        if(HOLD_SITES.contains(cls.getType()))for(Instruction i:m.getImplementation().getInstructions())if(warmerCheck(i))reads=true;
        for(Instruction i:m.getImplementation().getInstructions())if(colorConst(cls.getType(),i))reads=true;
        if(cls.getType().equals(TRANSIENT))for(Instruction i:m.getImplementation().getInstructions())if(noticeWidth(i)||noticeLeft(i))reads=true;
        boolean mediaHold=holdSite(cls,m);
        if(sites.isEmpty()&&!reads&&!mediaHold&&!settingsSite(cls,m)&&!progressSite(cls,m))return m;
        MutableMethodImplementation impl=new MutableMethodImplementation(m.getImplementation());
        ImmutableMethodReference mode=new ImmutableMethodReference(STYLE,"uiMode",Collections.singletonList("I"),"I");
        for(int i=0;i<impl.getInstructions().size();i++){
            Instruction insn=impl.getInstructions().get(i);
            if(!uiModeRead(insn))continue;
            int reg=((Instruction22c)insn).getRegisterA();
            impl.addInstruction(i+1,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,reg,1,mode));
            impl.addInstruction(i+2,new BuilderInstruction11x(Opcode.MOVE_RESULT,reg));
            uiModeHits.merge(cls.getType(),1,Integer::sum);i+=2;
        }
        if(cls.getType().equals(POLL)){
            ImmutableMethodReference resume=new ImmutableMethodReference(RESUME,"normalMap",Collections.singletonList("Ljava/lang/Integer;"),"Z");
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction insn=impl.getInstructions().get(i);
                if(!renderCheck(insn))continue;
                Instruction35c c=(Instruction35c)insn;
                impl.replaceInstruction(i,new BuilderInstruction35c(Opcode.INVOKE_STATIC,1,c.getRegisterC(),0,0,0,0,resume));
                retargetHits++;
            }
        }
        if(HOLD_SITES.contains(cls.getType())){
            ImmutableMethodReference hold=new ImmutableMethodReference(RESUME,"hold",Collections.singletonList("Landroid/content/ComponentName;"),"Z");
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction insn=impl.getInstructions().get(i);
                if(!warmerCheck(insn))continue;
                Instruction35c c=(Instruction35c)insn;
                impl.replaceInstruction(i,new BuilderInstruction35c(Opcode.INVOKE_STATIC,1,c.getRegisterC(),0,0,0,0,hold));
                holdHits++;
            }
        }
        if(cls.getType().equals(TRANSIENT)){
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction insn=impl.getInstructions().get(i);
                if(noticeWidth(insn)){
                    impl.replaceInstruction(i,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21s(Opcode.CONST_16,((com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21s)insn).getRegisterA(),470));
                    noticeWidthHits++;
                }else if(noticeLeft(insn)){
                    com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction22s a=(com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction22s)insn;
                    impl.replaceInstruction(i,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction22s(Opcode.ADD_INT_LIT16,a.getRegisterA(),a.getRegisterB(),-470));
                    noticeLeftHits++;
                }
            }
        }
        ImmutableMethodReference color=new ImmutableMethodReference(STYLE,"color",Collections.singletonList("I"),"I");
        for(int i=0;i<impl.getInstructions().size();i++){
            Instruction insn=impl.getInstructions().get(i);
            if(!colorConst(cls.getType(),insn))continue;
            int reg=((Instruction31i)insn).getRegisterA();
            impl.addInstruction(i+1,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,reg,1,color));
            impl.addInstruction(i+2,new BuilderInstruction11x(Opcode.MOVE_RESULT,reg));
            colorHits.merge(cls.getType(),1,Integer::sum);i+=2;
        }
        for(int i=0;i<impl.getInstructions().size();i++){
            Instruction insn=impl.getInstructions().get(i);
            if(insn.getOpcode()!=Opcode.CONST_HIGH16)continue;
            Instruction21ih c=(Instruction21ih)insn;
            for(Site s:sites){
                if(c.getNarrowLiteral()!=Float.floatToIntBits(s.from))continue;
                Instruction next=i+1<impl.getInstructions().size()?impl.getInstructions().get(i+1):null;
                if(!nextMatches(next,s.next))throw new IllegalStateException("Unexpected use after "+s.from+" in "+s.type+s.method);
                ImmutableMethodReference call=new ImmutableMethodReference(STYLE,s.call,Collections.emptyList(),"F");
                impl.replaceInstruction(i,new BuilderInstruction35c(Opcode.INVOKE_STATIC,0,0,0,0,0,0,call));
                impl.addInstruction(i+1,new BuilderInstruction11x(Opcode.MOVE_RESULT,c.getRegisterA()));
                s.hits++;i++;break;
            }
        }
        if(progressSite(cls,m)){
            // 7. Playback line on the bar's media area: 3 px -> 4 px, the stock ccNC thickness (owner's manual picture, 2026-12-18).
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction x=impl.getInstructions().get(i);
                if(x.getOpcode()==Opcode.CONST_HIGH16&&((Instruction21ih)x).getNarrowLiteral()==0x40400000){
                    impl.replaceInstruction(i,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21ih(Opcode.CONST_HIGH16,((Instruction21ih)x).getRegisterA(),0x40800000));
                    progressHits++;
                }
            }
        }
        if(settingsSite(cls,m)){
            // 6. The round button's "Setting" opens the merged theme settings app (was the hidden dev.neev.ccnc.settings).
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction x=impl.getInstructions().get(i);
                if(x.getOpcode()==Opcode.CONST_STRING&&"dev.neev.ccnc.settings".equals(((com.android.tools.smali.dexlib2.iface.reference.StringReference)((ReferenceInstruction)x).getReference()).getString())){
                    impl.replaceInstruction(i,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c(Opcode.CONST_STRING,((com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction)x).getRegisterA(),new com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference("kr.blackr.customsplit")));
                    settingsHits++;
                }
            }
        }
        if(mediaHold){
            // 5. Long press on the media area: MediaHold.touch(this,event) first; true = used up, return true.
            int self=impl.getRegisterCount()-2;
            com.android.tools.smali.dexlib2.builder.Label rest=impl.newLabelForIndex(0);
            impl.addInstruction(0,new BuilderInstruction35c(Opcode.INVOKE_STATIC,2,self,self+1,0,0,0,new ImmutableMethodReference(HOLD,"touch",Arrays.asList("Landroid/view/View;","Landroid/view/MotionEvent;"),"Z")));
            impl.addInstruction(1,new BuilderInstruction11x(Opcode.MOVE_RESULT,0));
            impl.addInstruction(2,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21t(Opcode.IF_EQZ,0,rest));
            impl.addInstruction(3,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11n(Opcode.CONST_4,0,1));
            impl.addInstruction(4,new BuilderInstruction11x(Opcode.RETURN,0));
            holdPatchHits++;
        }
        return new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),
                m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),impl);
    }
    static final String HOLD="Ldev/neev/ccnc_media/MediaHold;";
    static int holdPatchHits,settingsHits,progressHits;
    static boolean progressSite(ClassDef cls,Method m){return cls.getType().equals("Ldev/neev/ccnc_media/BottomMediaView;")&&m.getName().equals("dispatchDraw");}
    static boolean settingsSite(ClassDef cls,Method m){return cls.getType().equals("Ldev/neev/ccnc_media/AppSlot;")&&m.getName().equals("showSettings");}
    static boolean holdSite(ClassDef cls,Method m){return cls.getType().equals("Ldev/neev/ccnc_media/BottomMediaView;")&&m.getName().equals("onTouchEvent");}
    static byte[] canonical(ClassDef cls)throws Exception{
        DexPool pool=new DexPool(Opcodes.forApi(19));pool.internClass(cls);
        MemoryDataStore data=new MemoryDataStore();pool.writeTo(data);return data.getData();
    }
    static boolean target(String type){if(type.equals(POLL)||HOLD_SITES.contains(type)||type.equals(TRANSIENT))return true;if(UI_MODE.containsKey(type)||COLOR_SITES.containsKey(type))return true;for(Site s:SITES)if(s.type.equals(type))return true;return false;}
    public static void main(String[] args)throws Exception{
        Opcodes op=Opcodes.forApi(19);
        DexBackedDexFile base=DexFileFactory.loadDexFile(new File(args[0]),op);
        DexBackedDexFile added=DexFileFactory.loadDexFile(new File(args[1]),op);
        DexPool pool=new DexPool(op);
        Set<String> addedTypes=new HashSet<>();
        for(ClassDef cls:added.getClasses()){
            if(!cls.getType().equals(STYLE)&&!cls.getType().startsWith("Ldev/neev/ccnc_media/NavResume")&&!sheet(cls.getType())&&!notice(cls.getType())&&!cls.getType().startsWith("Ldev/neev/ccnc_media/MediaHold"))throw new IllegalStateException("Unexpected replacement "+cls.getType());
            addedTypes.add(cls.getType());pool.internClass(cls);
        }
        if(!addedTypes.contains(RESUME)||!addedTypes.contains(STYLE)||!addedTypes.contains(SHEET+";")||!addedTypes.contains(SHEET+"$Listener;")||!addedTypes.contains(NOTICE+";"))throw new IllegalStateException("Missing replacement classes");
        for(ClassDef cls:base.getClasses()){
            if(sheet(cls.getType())||notice(cls.getType()))continue;
            if(addedTypes.contains(cls.getType()))throw new IllegalStateException("Duplicate "+cls.getType());
            if(!target(cls.getType())){pool.internClass(cls);continue;}
            List<Method> direct=new ArrayList<>(),virtual=new ArrayList<>();
            for(Method m:cls.getDirectMethods())direct.add(patch(cls,m));
            for(Method m:cls.getVirtualMethods())virtual.add(patch(cls,m));
            pool.internClass(new ImmutableClassDef(cls.getType(),cls.getAccessFlags(),cls.getSuperclass(),cls.getInterfaces(),
                    cls.getSourceFile(),cls.getAnnotations(),cls.getStaticFields(),cls.getInstanceFields(),direct,virtual));
        }
        for(Site s:SITES)if(s.hits!=s.expected)throw new IllegalStateException(s.type+s.method+" "+s.from+" hits="+s.hits);
        if(holdHits!=2)throw new IllegalStateException("bar holds "+holdHits+" expected 2");
        if(noticeWidthHits!=1||noticeLeftHits!=1)throw new IllegalStateException("notice width "+noticeWidthHits+" left "+noticeLeftHits+" expected 1 and 1");
        if(progressHits!=1)throw new IllegalStateException("progress line "+progressHits);
        if(settingsHits!=1)throw new IllegalStateException("settings target "+settingsHits);
        if(holdPatchHits!=1||!addedTypes.contains(HOLD))throw new IllegalStateException("media hold patch "+holdPatchHits);
        if(retargetHits!=1)throw new IllegalStateException("render-mode checks "+retargetHits+" expected 1");
        if(!colorHits.equals(COLOR_SITES))throw new IllegalStateException("color consts "+colorHits+" expected "+COLOR_SITES);
        if(!uiModeHits.equals(UI_MODE))throw new IllegalStateException("uiMode reads "+uiModeHits+" expected "+UI_MODE);
        File out=new File(args[2]);
        FileDataStore store=new FileDataStore(out);
        try{pool.writeTo(store);}finally{store.close();}
        verify(base,DexFileFactory.loadDexFile(out,op),added);
    }
    static void verify(DexBackedDexFile before,DexBackedDexFile after,DexBackedDexFile added)throws Exception{
        Map<String,ClassDef> next=new HashMap<>();
        for(ClassDef c:after.getClasses())next.put(c.getType(),c);
        // The callers' view of the sheet must stay the same.
        ClassDef oldSheet=null,newSheet=next.get(SHEET+";");
        for(ClassDef c:before.getClasses())if(c.getType().equals(SHEET+";"))oldSheet=c;
        for(Method m:oldSheet.getMethods())if((m.getAccessFlags()&1)!=0){
            boolean found=false;for(Method n:newSheet.getMethods())if(n.equals(m))found=true;
            if(!found)throw new IllegalStateException("Public sheet method missing: "+m);
        }
        int unchanged=0,patched=0;
        for(ClassDef c:before.getClasses()){
            if(sheet(c.getType())||notice(c.getType()))continue;
            ClassDef d=next.get(c.getType());
            if(d==null)throw new IllegalStateException("Missing "+c.getType());
            boolean same=Arrays.equals(canonical(c),canonical(d));
            if(same==target(c.getType()))throw new IllegalStateException((same?"Unpatched ":"Unexpected change in ")+c.getType());
            if(same){unchanged++;continue;}
            patched++;
            for(Method m:c.getMethods()){
                Method n=null;for(Method x:d.getMethods())if(x.equals(m))n=x;
                List<Instruction> a=new ArrayList<>(),b=new ArrayList<>();
                if(m.getImplementation()!=null)for(Instruction i:m.getImplementation().getInstructions())a.add(i);
                if(n.getImplementation()!=null)for(Instruction i:n.getImplementation().getInstructions())b.add(i);
                int j=0;
                if(holdSite(c,m)){
                    MethodReference r=(MethodReference)((ReferenceInstruction)b.get(0)).getReference();
                    if(!r.getDefiningClass().equals(HOLD)||b.get(1).getOpcode()!=Opcode.MOVE_RESULT||b.get(2).getOpcode()!=Opcode.IF_EQZ||b.get(3).getOpcode()!=Opcode.CONST_4||b.get(4).getOpcode()!=Opcode.RETURN)throw new IllegalStateException("media hold prologue missing");
                    System.out.println("  "+c.getType()+"->"+m.getName()+": MediaHold.touch() first");
                    j=5;
                }
                for(int i=0;i<a.size();i++,j++){
                    Instruction x=a.get(i),y=b.get(j);
                    if(x.getOpcode()==y.getOpcode()&&warmerCheck(x)){
                        MethodReference r=(MethodReference)((ReferenceInstruction)y).getReference();
                        if(!r.getDefiningClass().equals(RESUME)||!r.getName().equals("hold"))throw new IllegalStateException("bar hold not routed in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": bar hold -> NavResume.hold()");
                        continue;
                    }
                    if(x.getOpcode()==y.getOpcode()&&renderCheck(x)){
                        MethodReference r=(MethodReference)((ReferenceInstruction)y).getReference();
                        if(!r.getDefiningClass().equals(RESUME)||!r.getName().equals("normalMap"))throw new IllegalStateException("render check not routed in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": render mode -> NavResume.normalMap()");
                        continue;
                    }
                    if(x.getOpcode()==y.getOpcode()){
                        if(colorConst(c.getType(),x)){
                            Instruction call=b.get(j+1),move=b.get(j+2);
                            if(call.getOpcode()!=Opcode.INVOKE_STATIC_RANGE||!"color".equals(((MethodReference)((ReferenceInstruction)call).getReference()).getName())||move.getOpcode()!=Opcode.MOVE_RESULT)
                                throw new IllegalStateException("color not wrapped in "+m);
                            j+=2;
                        }
                        if(uiModeRead(x)){
                            Instruction call=b.get(j+1),move=b.get(j+2);
                            if(call.getOpcode()!=Opcode.INVOKE_STATIC_RANGE||!"uiMode".equals(((MethodReference)((ReferenceInstruction)call).getReference()).getName())||move.getOpcode()!=Opcode.MOVE_RESULT)
                                throw new IllegalStateException("uiMode not wrapped in "+m);
                            System.out.println("  "+c.getType()+"->"+m.getName()+": uiMode -> UiStyle.uiMode()");
                            j+=2;
                        }
                        continue;
                    }
                    if(x.getOpcode()!=Opcode.CONST_HIGH16||y.getOpcode()!=Opcode.INVOKE_STATIC||b.get(j+1).getOpcode()!=Opcode.MOVE_RESULT)
                        throw new IllegalStateException("Unexpected change in "+m);
                    MethodReference r=(MethodReference)((ReferenceInstruction)y).getReference();
                    System.out.println("  "+c.getType()+"->"+m.getName()+": "+Float.intBitsToFloat(((Instruction21ih)x).getNarrowLiteral())+"f -> UiStyle."+r.getName()+"()");
                    j++;
                }
                if(j!=b.size())throw new IllegalStateException("Trailing change in "+m);
            }
        }
        int addedCount=0;for(ClassDef c:added.getClasses())addedCount++;
        System.out.println("Pleos colors: "+colorHits);
        System.out.println("Verified: "+patched+" classes patched, "+unchanged+" unchanged, "+addedCount+" replaced/added (UiStyle, NavResume, AppSlotSheet*, GlobalMediaNotice*)");
    }
}
