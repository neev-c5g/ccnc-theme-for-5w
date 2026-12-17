import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21ih;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21ih;
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.writer.io.FileDataStore;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Unify the theme's own panel corners on the installed DEX.
 * Only const/high16 float literals that feed a corner radius are replaced; every other
 * class must stay byte-identical after canonical re-encoding, and every listed site must
 * be found exactly once.
 */
public final class CornerPatch {
    static final float RADIUS = 10f;
    static final class Site {
        final String type, method; final float from; final String next; int hits;
        Site(String type, String method, float from, String next){this.type=type;this.method=method;this.from=from;this.next=next;}
    }
    static final Site[] SITES = {
        // Volume window top corners: 20*h/85 -> 10*h/85 (10 px at the stock 85 px height).
        new Site("Ldev/neev/ccnc_media/VolumePanelHook$Panel;", "onDraw", 20f, "mul-float"),
        // App slot sheet dialog.
        new Site("Ldev/neev/ccnc_media/AppSlotSheet;", "show", 20f, "setCornerRadius"),
        // Guidance list toggle button.
        new Site("Ldev/neev/ccnc_media/GuideOverlay;", "update", 8f, "setCornerRadius"),
        // Route bar capsule.
        new Site("Ldev/neev/ccnc_media/RouteBarView;", "<init>", 44f, "setCornerRadius"),
    };

    static Site site(ClassDef cls, Method m){
        for(Site s:SITES) if(s.type.equals(cls.getType()) && s.method.equals(m.getName())) return s;
        return null;
    }
    static boolean nextMatches(Instruction next, String expected, int register){
        if(next==null) return false;
        if(expected.equals("mul-float")) return next.getOpcode()==Opcode.MUL_FLOAT;
        if(!(next instanceof ReferenceInstruction)) return false;
        Object ref=((ReferenceInstruction)next).getReference();
        return ref instanceof MethodReference && expected.equals(((MethodReference)ref).getName());
    }
    static Method patch(Site s, Method m){
        MutableMethodImplementation impl=new MutableMethodImplementation(m.getImplementation());
        List<? extends Instruction> list=new ArrayList<>(impl.getInstructions());
        int fromBits=Float.floatToIntBits(s.from);
        for(int i=0;i<list.size();i++){
            Instruction insn=list.get(i);
            if(insn.getOpcode()!=Opcode.CONST_HIGH16) continue;
            Instruction21ih c=(Instruction21ih)insn;
            if(c.getNarrowLiteral()!=fromBits) continue;
            if(!nextMatches(i+1<list.size()?list.get(i+1):null, s.next, c.getRegisterA()))
                throw new IllegalStateException("Unexpected use after "+s.from+" in "+s.type+s.method);
            impl.replaceInstruction(i,new BuilderInstruction21ih(Opcode.CONST_HIGH16,c.getRegisterA(),Float.floatToIntBits(RADIUS)));
            s.hits++;
        }
        return new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),
                m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),impl);
    }
    static byte[] canonical(ClassDef cls)throws Exception{
        DexPool pool=new DexPool(Opcodes.forApi(19));pool.internClass(cls);
        MemoryDataStore data=new MemoryDataStore();pool.writeTo(data);return data.getData();
    }
    public static void main(String[] args)throws Exception{
        Opcodes op=Opcodes.forApi(19);
        DexBackedDexFile base=DexFileFactory.loadDexFile(new File(args[0]),op);
        DexPool pool=new DexPool(op);
        int classes=0;
        for(ClassDef cls:base.getClasses()){
            classes++;
            boolean touched=false;List<Method> direct=new ArrayList<>(),virtual=new ArrayList<>();
            for(Method m:cls.getDirectMethods()){Site s=site(cls,m);if(s!=null){direct.add(patch(s,m));touched=true;}else direct.add(m);}
            for(Method m:cls.getVirtualMethods()){Site s=site(cls,m);if(s!=null){virtual.add(patch(s,m));touched=true;}else virtual.add(m);}
            pool.internClass(touched?new ImmutableClassDef(cls.getType(),cls.getAccessFlags(),cls.getSuperclass(),cls.getInterfaces(),
                    cls.getSourceFile(),cls.getAnnotations(),cls.getStaticFields(),cls.getInstanceFields(),direct,virtual):cls);
        }
        for(Site s:SITES) if(s.hits!=1) throw new IllegalStateException(s.type+s.method+" hits="+s.hits);
        File out=new File(args[1]);
        FileDataStore store=new FileDataStore(out);
        try{pool.writeTo(store);}finally{store.close();}
        verify(base,DexFileFactory.loadDexFile(out,op),classes);
    }
    /** Every class but the four targets is unchanged; targets differ only in the listed literals. */
    static void verify(DexBackedDexFile before, DexBackedDexFile after, int count)throws Exception{
        Map<String,ClassDef> next=new HashMap<>();
        for(ClassDef c:after.getClasses()) next.put(c.getType(),c);
        if(next.size()!=count) throw new IllegalStateException("Class count changed");
        int changed=0;
        for(ClassDef c:before.getClasses()){
            ClassDef d=next.get(c.getType());
            if(d==null) throw new IllegalStateException("Missing "+c.getType());
            boolean same=Arrays.equals(canonical(c),canonical(d));
            boolean target=false;for(Site s:SITES) if(s.type.equals(c.getType())) target=true;
            if(same==target) throw new IllegalStateException((target?"Unpatched ":"Unexpected change in ")+c.getType());
            if(target){
                changed++;
                for(Method m:c.getMethods()){
                    Method n=null;for(Method x:d.getMethods()) if(x.equals(m)) n=x;
                    List<Instruction> a=new ArrayList<>(),b=new ArrayList<>();
                    if(m.getImplementation()!=null) for(Instruction i:m.getImplementation().getInstructions()) a.add(i);
                    if(n.getImplementation()!=null) for(Instruction i:n.getImplementation().getInstructions()) b.add(i);
                    if(a.size()!=b.size()) throw new IllegalStateException("Instruction count changed in "+m);
                    for(int i=0;i<a.size();i++){
                        Instruction x=a.get(i),y=b.get(i);
                        if(x.getOpcode()!=y.getOpcode()) throw new IllegalStateException("Opcode changed in "+m);
                        if(x.getOpcode()==Opcode.CONST_HIGH16){
                            int l0=((Instruction21ih)x).getNarrowLiteral(),l1=((Instruction21ih)y).getNarrowLiteral();
                            if(l0!=l1) System.out.println("  "+c.getType()+"->"+m.getName()+": "+Float.intBitsToFloat(l0)+"f -> "+Float.intBitsToFloat(l1)+"f");
                        }
                    }
                }
            }
        }
        if(changed!=SITES.length) throw new IllegalStateException("Changed classes: "+changed);
        System.out.println("Verified: "+changed+" classes patched, "+(count-changed)+" unchanged");
    }
}
