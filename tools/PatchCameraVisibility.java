import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.*;
import com.android.tools.smali.dexlib2.builder.*;
import com.android.tools.smali.dexlib2.builder.instruction.*;
import com.android.tools.smali.dexlib2.immutable.*;
import com.android.tools.smali.dexlib2.immutable.reference.*;
import com.android.tools.smali.dexlib2.writer.io.*;
import com.android.tools.smali.dexlib2.writer.pool.*;
import java.io.File;
import java.util.*;

/** Injects one camera-only observer registration into a supplied theme DEX. */
public final class PatchCameraVisibility {
    private static final String ENTRY="Ldev/neev/ccnc_media/UniversalEntry;";
    private static final String OBSERVER="Ldev/neev/ccnc_media/CameraVisibilityObserver;";
    private static final MethodReference CALL=new ImmutableMethodReference(OBSERVER,"install",
            Arrays.asList("Lhmgapi/hook/ModContext;","Lhmgapi/hook/LoadedApp;"),"V");
    private static byte[] one(ClassDef c)throws Exception{DexPool p=new DexPool(Opcodes.forApi(19));p.internClass(c);MemoryDataStore d=new MemoryDataStore();p.writeTo(d);return d.getData();}
    private static Map<String,ClassDef> read(String file)throws Exception{Map<String,ClassDef> result=new TreeMap<>();for(ClassDef c:DexFileFactory.loadDexFile(new File(file),Opcodes.forApi(19)).getClasses())result.put(c.getType(),c);return result;}
    private static ClassDef patch(ClassDef c,boolean reverse){
        List<Method> methods=new ArrayList<>();int count=0;
        for(Method m:c.getMethods()){
            if(!m.getName().equals("appLoaded") || !m.getParameterTypes().toString().equals("[Lhmgapi/hook/ModContext;, Lhmgapi/hook/LoadedApp;]")){methods.add(m);continue;}
            if(!"V".equals(m.getReturnType()) || m.getImplementation()==null)throw new IllegalStateException("entry signature");
            MutableMethodImplementation body=new MutableMethodImplementation(m.getImplementation());int first=body.getRegisterCount()-2;
            if(first<1)throw new IllegalStateException("registers");
            if(!reverse)body.addInstruction(0,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,first,2,CALL));
            else{
                Instruction i=body.getInstructions().get(0);
                if(i.getOpcode()!=Opcode.INVOKE_STATIC_RANGE || !(i instanceof ReferenceInstruction) || !(i instanceof RegisterRangeInstruction)
                        || !CALL.toString().equals(((ReferenceInstruction)i).getReference().toString())
                        || ((RegisterRangeInstruction)i).getStartRegister()!=first || ((RegisterRangeInstruction)i).getRegisterCount()!=2)
                    throw new IllegalStateException("injected call missing");
                body.removeInstruction(0);
            }
            methods.add(new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),body));count++;
        }
        if(count!=1)throw new IllegalStateException("entry not unique");
        return new ImmutableClassDef(c.getType(),c.getAccessFlags(),c.getSuperclass(),c.getInterfaces(),c.getSourceFile(),c.getAnnotations(),c.getFields(),methods);
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("baseline.dex observer.dex output.dex");
        Map<String,ClassDef> original=read(args[0]),extra=read(args[1]);
        if(!original.containsKey(ENTRY) || !extra.containsKey(OBSERVER) || original.containsKey(OBSERVER))throw new IllegalStateException("wrong baseline or observer");
        Map<String,ClassDef> expected=new TreeMap<>(original);expected.put(ENTRY,patch(original.get(ENTRY),false));
        for(ClassDef c:extra.values()){
            if(!c.getType().startsWith("Ldev/neev/ccnc_media/CameraVisibility"))throw new IllegalStateException("unexpected class "+c.getType());
            if(expected.put(c.getType(),c)!=null)throw new IllegalStateException("class already exists "+c.getType());
        }
        DexPool pool=new DexPool(Opcodes.forApi(19));for(ClassDef c:expected.values())pool.internClass(c);pool.writeTo(new FileDataStore(new File(args[2])));
        Map<String,ClassDef> actual=read(args[2]);if(!actual.keySet().equals(expected.keySet()))throw new IllegalStateException("class set changed");
        for(ClassDef c:original.values()){
            ClassDef result=actual.get(c.getType());if(ENTRY.equals(c.getType()))result=patch(result,true);
            if(!Arrays.equals(one(c),one(result)))throw new IllegalStateException("unexpected change "+c.getType());
        }
        for(ClassDef c:extra.values())if(!Arrays.equals(one(c),one(actual.get(c.getType()))))throw new IllegalStateException("observer changed "+c.getType());
        System.out.println("Camera registration added; "+(original.size()-1)+" other classes byte-identical; entry reverse-patch exact; observer classes="+extra.size());
    }
}
