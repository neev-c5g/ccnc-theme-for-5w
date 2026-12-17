import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;
import com.android.tools.smali.dexlib2.iface.reference.Reference;
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef;
import com.android.tools.smali.dexlib2.writer.io.FileDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Merge {
    // javac checks the source tree, but the vehicle loads the merged DEX.
    // Check direct calls between bundled theme classes after release filtering.
    static void verifyBundledCalls(DexBackedDexFile dex) {
        Set<MethodReference> definitions = new HashSet<>();
        for (ClassDef cls : dex.getClasses()) {
            for (Method method : cls.getMethods()) definitions.add(method);
        }
        for (ClassDef cls : dex.getClasses()) {
            for (Method method : cls.getMethods()) {
                if (method.getImplementation() == null) continue;
                for (Instruction insn : method.getImplementation().getInstructions()) {
                    switch (insn.getOpcode()) {
                        case INVOKE_DIRECT: case INVOKE_DIRECT_RANGE:
                        case INVOKE_STATIC: case INVOKE_STATIC_RANGE:
                            Reference ref = ((ReferenceInstruction) insn).getReference();
                            MethodReference target = (MethodReference) ref;
                            if (target.getDefiningClass().startsWith("Ldev/neev/")
                                    && !definitions.contains(target))
                                throw new IllegalStateException(method + " calls missing " + target);
                            break;
                        default: break;
                    }
                }
            }
        }
    }
    // Apply the migration while reading the hash-pinned binary input. DexPool rebuilds
    // indices for types, debug info, instructions and annotations from this view.
    static String rename(String value) {
        return value.replace("dev/ev6/", "dev/neev/").replace("dev.ev6.", "dev.neev.").replace("EV6 Now Playing", "ccnc_media")
                .replace("NowPlaying", "CcncMedia")
                .replace("nowPlaying", "ccncMedia")
                .replace("nowplaying", "ccnc_media")
                .replace("now-playing", "ccnc_media")
                // These are private theme IDs shared by the two processes that
                // load this same DEX; rewrite definitions and uses together.
                .replace("ev6_navi_probe.", "neev_navi_probe.")
                .replace("ev6_media_probe.", "neev_media_probe.")
                .replace("ev6_bt_osd.", "neev_bt_osd.")
                .replace("ev6.ccnc_media.research.v1", "neev.ccnc_media.research.v1")
                .replace("EV6Overlay", "NEEVOverlay")
                .replace("EV6 Media Notice", "NEEV Media Notice")
                .replace("EV6_NP_", "NEEV_NP_")
                .replace("ev6-", "neev-");
    }

    static final class MediaDex extends DexBackedDexFile {
        MediaDex(Opcodes op, byte[] bytes) { super(op, bytes); }
        private final OptionalIndexedSection<String> original = super.getStringSection();
        private final OptionalIndexedSection<String> renamed = new OptionalIndexedSection<String>() {
            public int size() { return original.size(); }
            public int getOffset(int index) { return original.getOffset(index); }
            public String get(int index) { return rename(original.get(index)); }
            public String getOptional(int index) { return index == -1 ? null : get(index); }
        };
        @Override public OptionalIndexedSection<String> getStringSection() { return renamed; }
    }

    // Keep the installed entry points when the working tree also contains
    // unreleased integrations. The USB registration delegates to UsbNoticeFilter.
    static ClassDef updateUsbRegistration(ClassDef baseline, ClassDef update) {
        Method registration = null;
        Method btRegistration = null;
        for (Method method : update.getDirectMethods()) {
            if (method.getName().equals("suppressStartupUsbNotices")) registration = method;
            if (method.getName().equals("suppressStartupAvOff")) btRegistration = method;
        }
        List<Method> methods = new ArrayList<>();
        boolean found = false;
        boolean foundBt = false;
        for (Method method : baseline.getMethods()) {
            if (method.equals(btRegistration)) {
                methods.add(btRegistration);
                foundBt = true;
            } else if (method.equals(registration)) {
                methods.add(registration);
                found = true;
            } else {
                methods.add(method);
            }
        }
        if (!found) throw new IllegalStateException("Missing compatible USB registration");
        if (!foundBt) throw new IllegalStateException("Missing compatible Bluetooth registration");
        return new ImmutableClassDef(baseline.getType(), baseline.getAccessFlags(), baseline.getSuperclass(),
                baseline.getInterfaces(), baseline.getSourceFile(), baseline.getAnnotations(), baseline.getFields(), methods);
    }

    public static void main(String[] args) throws Exception {
        Opcodes op = Opcodes.forApi(19);
        MediaDex original = new MediaDex(op, Files.readAllBytes(Paths.get(args[0])));
        DexBackedDexFile replacements = DexFileFactory.loadDexFile(new File(args[1]), op);
        Set<String> replaced = new HashSet<>();
        DexPool pool = new DexPool(op);
        boolean release = args.length == 4 && "--release".equals(args[3]);
        ClassDef entry = null;
        ClassDef handle = null;
        for (ClassDef cls : replacements.getClasses()) {
            if (release && cls.getType().equals("Ldev/neev/ccnc_media/UniversalEntry;")) {
                entry = cls;
                continue;
            }
            if (release && cls.getType().equals("Ldev/neev/edge/EdgeHandle$Handle;")) {
                handle = cls;
                continue;
            }
            replaced.add(cls.getType());
            pool.internClass(cls);
        }
        boolean updatedEntry = false;
        for (ClassDef cls : original.getClasses()) {
            String type = cls.getType();
            if (entry != null && type.equals(entry.getType())) {
                pool.internClass(updateUsbRegistration(cls, entry));
                updatedEntry = true;
                continue;
            }
            if (handle != null && type.equals(handle.getType())) {
                // Preserve baseline synthetic accessors to the baseline outer class.
                List<Method> virtual = new ArrayList<>();
                int count = 0;
                for (Method originalMethod : cls.getVirtualMethods()) {
                    Method chosen = originalMethod;
                    for (Method candidate : handle.getVirtualMethods()) {
                        if (candidate.equals(originalMethod) && ("onDraw".equals(candidate.getName())
                                || "showBar".equals(candidate.getName()))) {
                            chosen = candidate;
                            count++;
                        }
                    }
                    virtual.add(chosen);
                }
                if (count != 2) throw new IllegalStateException("Unexpected release handle methods");
                pool.internClass(new ImmutableClassDef(type,cls.getAccessFlags(),cls.getSuperclass(),
                        cls.getInterfaces(),cls.getSourceFile(),cls.getAnnotations(),cls.getStaticFields(),
                        cls.getInstanceFields(),cls.getDirectMethods(),virtual));
                continue;
            }
            int inner = type.indexOf('$');
            if (replaced.contains(type) || (inner >= 0 && replaced.contains(type.substring(0, inner) + ";"))) continue;
            pool.internClass(cls);
        }
        if (release && !updatedEntry) throw new IllegalStateException("Missing release entry");
        File out = new File(args[2]);
        FileDataStore store = new FileDataStore(out);
        try { pool.writeTo(store); } finally { store.close(); }
        DexBackedDexFile check = DexFileFactory.loadDexFile(out, op);
        verifyBundledCalls(check);
        for (String value : check.getStringSection()) {
            // The old directory name is used only to migrate/retain existing
            // logs. It is never used for new storage or IPC.
            if (!rename(value).equals(value) && !"ev6-ccnc_media-prototype".equals(value))
                throw new IllegalStateException("Unmigrated media name: " + value);
        }
    }
}
