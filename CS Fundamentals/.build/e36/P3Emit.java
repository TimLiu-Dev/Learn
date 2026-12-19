import java.lang.classfile.*;
import java.lang.constant.*;
import java.nio.file.*;
import java.util.List;
import java.util.stream.Collectors;
import static java.lang.constant.ConstantDescs.CD_int;

public class P3Emit {
    public static void main(String[] args) throws Exception {
        List<Ir.IrFun> fns = Ir.lowerAll(Files.readString(Path.of("primes.mini")));
        fns.forEach(Opt::optimise);
        byte[] bytes = Emit.emitClass("Primes", fns);
        Files.createDirectories(Path.of("classes"));
        Files.write(Path.of("classes/Primes.class"), bytes);
        System.out.println("wrote classes/Primes.class, " + bytes.length + " bytes");
        System.out.println("verifier errors: " + ClassFile.of().verify(bytes));

        ClassModel model = ClassFile.of().parse(bytes);                    // read our own class file back
        for (MethodModel m : model.methods()) {
            var code = m.findAttribute(Attributes.code()).get();
            System.out.println("  " + m.methodName().stringValue() + m.methodTypeSymbol().descriptorString()
                    + "  max_stack=" + code.maxStack() + " max_locals=" + code.maxLocals());
        }

        Process run = new ProcessBuilder("java", "-cp", "classes", "Primes").redirectErrorStream(true).start();
        String out = new String(run.getInputStream().readAllBytes()).strip();
        System.out.println("java -cp classes Primes:\n" + out.lines().map(l -> "  " + l).collect(Collectors.joining("\n")));

        // Two hand-made broken methods. iadd needs two ints and gets one: the builder itself refuses.
        try {
            ClassFile.of().build(ClassDesc.of("Broken"), cls ->
                    cls.withMethodBody("f", MethodTypeDesc.of(CD_int), ClassFile.ACC_STATIC, code -> code.iconst_1().iadd().ireturn()));
        } catch (IllegalArgumentException e) {
            System.out.println("builder: " + e.getMessage().lines().findFirst().orElseThrow());
        }
        // ireturn of a null reference has the right stack depth but the wrong type: the verifier catches it.
        byte[] wrongType = ClassFile.of().build(ClassDesc.of("Broken"), cls ->
                cls.withMethodBody("g", MethodTypeDesc.of(CD_int), ClassFile.ACC_STATIC, code -> code.aconst_null().ireturn()));
        System.out.println("verifier: " + ClassFile.of().verify(wrongType).stream()
                .map(e -> e.getMessage().lines().findFirst().orElseThrow()).collect(Collectors.joining(", ")));
    }
}
