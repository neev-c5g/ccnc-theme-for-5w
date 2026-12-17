import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.DexFile;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.reference.FieldReference;
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;
import com.android.tools.smali.dexlib2.iface.reference.Reference;
import com.android.tools.smali.dexlib2.iface.reference.StringReference;
import com.android.tools.smali.dexlib2.iface.reference.TypeReference;
import java.io.File;
import java.util.Set;
import java.util.TreeSet;

/** Reference inventory, not a proof of unchanged code behavior. */
public final class CompareWarmerExternalReferences {
    private static boolean target(String name) {
        return name.startsWith("Lkr/blackr/split/hook/StockPanelEntry$")
            || name.equals("Lkr/blackr/split/hook/StockPanelEntry;")
            || name.equals("Lkr/blackr/split/hook/ClimatePopupFinish;")
            || name.equals("Lkr/blackr/split/core/ClimatePanelOwnership;")
            || name.equals("Lkr/blackr/split/core/ClimateRailRestore;");
    }
    private static Set<String> references(String path) throws Exception {
        Set<String> result = new TreeSet<>();
        DexFile dex = DexFileFactory.loadDexFile(new File(path), Opcodes.forApi(19));
        boolean foundEntry = false;
        for (ClassDef type : dex.getClasses()) {
            if (!target(type.getType())) continue;
            if (type.getType().equals("Lkr/blackr/split/hook/StockPanelEntry;")) foundEntry = true;
            for (Method method : type.getMethods()) {
                if (method.getImplementation() == null) continue;
                for (Instruction insn : method.getImplementation().getInstructions()) {
                    if (!(insn instanceof ReferenceInstruction)) continue;
                    Reference ref = ((ReferenceInstruction) insn).getReference();
                    if (ref instanceof MethodReference) {
                        MethodReference call = (MethodReference) ref;
                        if (!target(call.getDefiningClass())) result.add("method " + call);
                    } else if (ref instanceof FieldReference) {
                        FieldReference field = (FieldReference) ref;
                        if (!target(field.getDefiningClass())) result.add("field " + field);
                    } else if (ref instanceof TypeReference) {
                        String name = ((TypeReference) ref).getType();
                        if (!target(name)) result.add("type " + name);
                    } else if (ref instanceof StringReference) {
                        result.add("string " + ((StringReference) ref).getString());
                    }
                }
            }
        }
        if (!foundEntry) throw new IllegalArgumentException("Missing StockPanelEntry in " + path);
        return result;
    }
    public static void main(String[] args) throws Exception {
        Set<String> before = references(args[0]);
        Set<String> after = references(args[1]);
        Set<String> added = new TreeSet<>(after);
        added.removeAll(before);
        Set<String> removed = new TreeSet<>(before);
        removed.removeAll(after);
        System.out.println("Added external references:");
        for (String ref : added) System.out.println(ref);
        System.out.println("Removed external references:");
        for (String ref : removed) System.out.println(ref);
        if (!added.isEmpty() || !removed.isEmpty()) {
            System.err.println("Reference differences require review.");
            System.exit(1);
        }
        System.out.println("External references match; internal behavior is not covered.");
    }
}
