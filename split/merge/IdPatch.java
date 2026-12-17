import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.builder.BuilderInstruction;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction31c;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.Field;
import com.android.tools.smali.dexlib2.iface.value.StringEncodedValue;
import com.android.tools.smali.dexlib2.immutable.ImmutableField;
import com.android.tools.smali.dexlib2.immutable.value.ImmutableStringEncodedValue;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.reference.StringReference;
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference;
import com.android.tools.smali.dexlib2.writer.io.FileDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.File;
import java.util.*;

/** Replaces one string constant (the mod id) everywhere in a DEX: IdPatch in.dex out.dex old new. Prints the count. */
public final class IdPatch {
    public static void main(String[] a) throws Exception {
        DexFile in=DexFileFactory.loadDexFile(new File(a[0]),Opcodes.forApi(19));
        String from=a[2],to=a[3];int count=0,fieldCount=0;
        List<ClassDef> out=new ArrayList<>();
        for(ClassDef c:in.getClasses()){
            List<Method> methods=new ArrayList<>();boolean changed=false;
            for(Method m:c.getMethods()){
                if(m.getImplementation()==null){methods.add(m);continue;}
                boolean hit=false;
                for(Instruction i:m.getImplementation().getInstructions())
                    if(i instanceof ReferenceInstruction && ((ReferenceInstruction)i).getReference() instanceof StringReference
                            && from.equals(((StringReference)((ReferenceInstruction)i).getReference()).getString()))hit=true;
                if(!hit){methods.add(m);continue;}
                MutableMethodImplementation impl=new MutableMethodImplementation(m.getImplementation());
                List<BuilderInstruction> list=impl.getInstructions();
                for(int k=0;k<list.size();k++){
                    BuilderInstruction i=list.get(k);
                    if(i instanceof ReferenceInstruction && ((ReferenceInstruction)i).getReference() instanceof StringReference
                            && from.equals(((StringReference)((ReferenceInstruction)i).getReference()).getString())){
                        impl.replaceInstruction(k,new BuilderInstruction31c(Opcode.CONST_STRING_JUMBO,((OneRegisterInstruction)i).getRegisterA(),new ImmutableStringReference(to)));
                        count++;
                    }
                }
                methods.add(new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),impl));
                changed=true;
            }
            List<Field> fields=new ArrayList<>();
            for(Field f:c.getFields()){
                if(f.getInitialValue() instanceof StringEncodedValue && from.equals(((StringEncodedValue)f.getInitialValue()).getValue())){
                    fields.add(new ImmutableField(f.getDefiningClass(),f.getName(),f.getType(),f.getAccessFlags(),new ImmutableStringEncodedValue(to),f.getAnnotations(),f.getHiddenApiRestrictions()));
                    changed=true;fieldCount++;System.out.println("IdPatch field "+c.getType()+"->"+f.getName());
                }else fields.add(f);
            }
            if(changed)System.out.println("IdPatch class "+c.getType());
            out.add(changed?new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),fields,methods):c);
        }
        DexPool pool=new DexPool(Opcodes.forApi(19));
        for(ClassDef c:out)pool.internClass(c);
        pool.writeTo(new FileDataStore(new File(a[1])));
        System.out.println("IdPatch fields "+fieldCount);
        System.out.println("IdPatch replaced "+count);
    }
}
