import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.HashSet;
import java.util.Set;

/** Verify the logger still links, while every invocation of export is a no-op. */
public final class UsbLogExportDexTest {
    private static final String STORE="Ldev/neev/ccnc_media/BoundedEventStore;";
    private static final String LOGGER="Ldev/neev/ccnc_media/PrototypeEventLog";
    private static DexBackedDexFile read(String path)throws Exception {
        return DexFileFactory.loadDexFile(new File(path),Opcodes.forApi(19));
    }
    private static ClassDef find(DexBackedDexFile dex,String type) {
        for(ClassDef cls:dex.getClasses())if(type.equals(cls.getType()))return cls;
        throw new IllegalStateException("Missing class "+type);
    }
    private static Set<String> methods(ClassDef cls) {
        Set<String> result=new HashSet<>();
        for(Method m:cls.getMethods()) result.add(m.getName()+m.getParameterTypes()+m.getReturnType());
        return result;
    }
    private static boolean caller(DexBackedDexFile dex) {
        for(ClassDef cls:dex.getClasses()) if(cls.getType().startsWith(LOGGER))
            for(Method m:cls.getMethods()) if(m.getImplementation()!=null)
                for(Instruction i:m.getImplementation().getInstructions()) if(i instanceof ReferenceInstruction) {
                    Object ref=((ReferenceInstruction)i).getReference();
                    if(ref instanceof MethodReference){
                        MethodReference mr=(MethodReference)ref;
                        if(STORE.equals(mr.getDefiningClass()) && "export".equals(mr.getName()))return true;
                    }
                }
        return false;
    }
    private static byte[] canonical(ClassDef cls)throws Exception {
        DexPool pool=new DexPool(Opcodes.forApi(19));pool.internClass(cls);
        MemoryDataStore data=new MemoryDataStore();pool.writeTo(data);return data.getData();
    }
    public static void main(String[] args)throws Exception {
        DexBackedDexFile before=read(args[0]),after=read(args[1]);
        if(!caller(before)||!caller(after))throw new IllegalStateException("Missing logger export call");
        ClassDef oldStore=find(before,STORE),newStore=find(after,STORE);
        if(!methods(newStore).containsAll(methods(oldStore)))
            throw new IllegalStateException("Store ABI changed");
        int found=0;
        for(Method m:newStore.getMethods())if("export".equals(m.getName())){
            if(!m.getParameterTypes().toString().equals("[Ljava/io/File;, Ljava/lang/String;]") || !"V".equals(m.getReturnType()))
                throw new IllegalStateException("Unexpected export signature");
            int count=0;
            for(Instruction i:m.getImplementation().getInstructions()){
                if(i.getOpcode()!=com.android.tools.smali.dexlib2.Opcode.RETURN_VOID)
                    throw new IllegalStateException("USB export can still do work");
                count++;
            }
            if(count!=1)throw new IllegalStateException("Unexpected export instruction count");
            found++;
        }
        if(found!=1)throw new IllegalStateException("Export not unique");
        DexBackedDexFile renamed=new Merge.MediaDex(Opcodes.forApi(19),Files.readAllBytes(new File(args[0]).toPath()));
        Map<String,ClassDef> classes=new TreeMap<>();
        for(ClassDef cls:after.getClasses())classes.put(cls.getType(),cls);
        int unchanged=0;
        for(ClassDef cls:renamed.getClasses()){
            if(cls.getType().equals(STORE) || cls.getType().startsWith(STORE.substring(0,STORE.length()-1)+"$"))continue;
            // 1.0.5 replaces only the camera observer to stop its logcat warning.
            if(cls.getType().startsWith("Ldev/neev/ccnc_media/CameraVisibility")){classes.remove(cls.getType());continue;}
            ClassDef output=classes.remove(cls.getType());
            if(output==null || !Arrays.equals(canonical(cls),canonical(output)))
                throw new IllegalStateException("Unexpected class modification "+cls.getType());
            unchanged++;
        }
        System.out.println("USB logger caller retained; store ABI retained; export is one return-void; "+unchanged+" other classes unchanged after identity rename");
    }
}
