// minic: the whole compiler. Source file in, verified class file out.
//   usage: java Minic.java file.mini [--no-opt]
import java.lang.classfile.ClassFile;
import java.nio.file.*;
import java.util.*;

public class Minic {
    public static void main(String[] args) throws Exception {
        Path file = Path.of(args[0]);
        String base = file.getFileName().toString().replaceFirst("\\.mini$", "");
        String className = Character.toUpperCase(base.charAt(0)) + base.substring(1);
        List<Ir.IrFun> fns;
        try {
            fns = Ir.lowerAll(Files.readString(file));                       // parse, check, lower
        } catch (CompileError e) {
            System.err.println(e.getMessage());
            System.exit(1);
            return;
        }
        if (!List.of(args).contains("--no-opt")) fns.forEach(fn -> System.out.println(Opt.optimise(fn)));
        byte[] bytes = Emit.emitClass(className, fns);
        var errors = ClassFile.of().verify(bytes);
        if (!errors.isEmpty()) throw new IllegalStateException("generated code failed verification: " + errors);
        Files.createDirectories(Path.of("classes"));
        Files.write(Path.of("classes", className + ".class"), bytes);
        System.out.println("classes/" + className + ".class: " + bytes.length + " bytes, verified");
    }
}
