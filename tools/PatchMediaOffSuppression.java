import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.*;
import com.android.tools.smali.dexlib2.builder.*;
import com.android.tools.smali.dexlib2.builder.instruction.*;
import com.android.tools.smali.dexlib2.immutable.*;
import com.android.tools.smali.dexlib2.writer.io.*;
import com.android.tools.smali.dexlib2.writer.pool.*;
import java.io.File;
import java.util.*;

/** Narrowly fix the installed suppression callback; does not install anything. */
public final class PatchMediaOffSuppression {
    private static final String TARGET="Ldev/neev/ccnc_media/UniversalEntry$5;";
    private static final String FIELD=TARGET+"->val$modes:[I";
    private static byte[] one(ClassDef c)throws Exception {
        DexPool p=new DexPool(Opcodes.forApi(19));p.internClass(c);
        MemoryDataStore out=new MemoryDataStore();p.writeTo(out);return out.getData();
    }
    private static Map<String,ClassDef> read(String path)throws Exception {
        Map<String,ClassDef> result=new TreeMap<>();
        for(ClassDef c:DexFileFactory.loadDexFile(new File(path),Opcodes.forApi(19)).getClasses())result.put(c.getType(),c);
        return result;
    }
    private static ClassDef patch(ClassDef c,boolean reverse) {
        List<Method> methods=new ArrayList<>();int count=0;
        for(Method m:c.getMethods()) {
            if(!m.getName().equals("beforeHookedMethod") || !m.getParameterTypes().toString().equals("[Lhmgapi/hook/MethodHook$Param;]")) {methods.add(m);continue;}
            if(!"V".equals(m.getReturnType()) || m.getImplementation()==null)throw new IllegalStateException("callback signature");
            MutableMethodImplementation b=new MutableMethodImplementation(m.getImplementation());
            if(b.getRegisterCount()!=4)throw new IllegalStateException("unexpected register count");
            if(!reverse) {
                List<? extends Instruction> ins=b.getInstructions();
                if(ins.size()!=19 || ins.get(3).getOpcode()!=Opcode.IF_EQZ || ins.get(4).getOpcode()!=Opcode.IGET_OBJECT
                        || ins.get(8).getOpcode()!=Opcode.IGET_OBJECT || ins.get(12).getOpcode()!=Opcode.CONST_4
                        || !(ins.get(8) instanceof ReferenceInstruction)
                        || !FIELD.equals(((ReferenceInstruction)ins.get(8)).getReference().toString()))throw new IllegalStateException("unexpected installed callback");
                FieldReference modes=(FieldReference)((ReferenceInstruction)ins.get(8)).getReference();
                Label suppress=b.newLabelForIndex(12);
                b.addInstruction(4,new BuilderInstruction22c(Opcode.IGET_OBJECT,1,2,modes));
                b.addInstruction(5,new BuilderInstruction21t(Opcode.IF_EQZ,1,suppress));
            } else {
                List<? extends Instruction> ins=b.getInstructions();
                if(ins.size()!=21 || ins.get(4).getOpcode()!=Opcode.IGET_OBJECT || ins.get(5).getOpcode()!=Opcode.IF_EQZ
                        || !FIELD.equals(((ReferenceInstruction)ins.get(4)).getReference().toString()))throw new IllegalStateException("unexpected patched callback");
                b.removeInstruction(5);b.removeInstruction(4);
            }
            methods.add(new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),b));count++;
        }
        if(count!=1)throw new IllegalStateException("callback not unique");
        return new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),c.getFields(),methods);
    }
    private static void verifyBranch(ClassDef target){
        for(Method m:target.getMethods())if(m.getName().equals("beforeHookedMethod")){
            List<Instruction> ins=new ArrayList<>();for(Instruction i:m.getImplementation().getInstructions())ins.add(i);
            if(ins.size()!=21 || !(ins.get(5) instanceof OffsetInstruction) || !(ins.get(5) instanceof OneRegisterInstruction)
                    || ((OneRegisterInstruction)ins.get(5)).getRegisterA()!=1
                    || ins.get(14).getOpcode()!=Opcode.CONST_4 || ins.get(15).getOpcode()!=Opcode.INVOKE_VIRTUAL
                    || !(ins.get(15) instanceof ReferenceInstruction)
                    || !"Lhmgapi/hook/MethodHook$Param;->setResult(Ljava/lang/Object;)V".equals(((ReferenceInstruction)ins.get(15)).getReference().toString()))
                throw new IllegalStateException("unexpected null-mode branch");
            int branchAddress=0,targetAddress=0;
            for(int i=0;i<14;i++){if(i<5)branchAddress+=ins.get(i).getCodeUnits();targetAddress+=ins.get(i).getCodeUnits();}
            if(branchAddress+((OffsetInstruction)ins.get(5)).getCodeOffset()!=targetAddress)
                throw new IllegalStateException("null-mode branch does not target setResult");
            return;
        }
        throw new IllegalStateException("callback missing");
    }
    public static void main(String[] args)throws Exception {
        if(args.length!=2)throw new IllegalArgumentException("input.dex output.dex");
        Map<String,ClassDef> original=read(args[0]);ClassDef target=original.get(TARGET);
        if(target==null)throw new IllegalStateException("target class missing");
        Map<String,ClassDef> expected=new TreeMap<>(original);expected.put(TARGET,patch(target,false));
        DexPool pool=new DexPool(Opcodes.forApi(19));for(ClassDef c:expected.values())pool.internClass(c);
        pool.writeTo(new FileDataStore(new File(args[1])));
        Map<String,ClassDef> actual=read(args[1]);
        if(!actual.keySet().equals(expected.keySet()))throw new IllegalStateException("class set changed");
        verifyBranch(actual.get(TARGET));
        for(ClassDef c:original.values()) {
            ClassDef result=actual.get(c.getType());if(TARGET.equals(c.getType()))result=patch(result,true);
            if(!Arrays.equals(one(c),one(result)))throw new IllegalStateException("unexpected class change "+c.getType());
        }
        System.out.println("Media Off callback null-mode short circuit inserted; "+(original.size()-1)+" other classes byte-identical; reverse patch matches baseline");
    }
}
