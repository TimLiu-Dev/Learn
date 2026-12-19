import java.lang.classfile.*;
import java.lang.constant.*;
import java.util.*;
import java.util.stream.*;
import static java.lang.constant.ConstantDescs.*;

// The back end: IR -> a real JVM class file, written with the JDK's ClassFile API (java.lang.classfile, final in JDK 24).
public class Emit {
    static final ClassDesc CD_System = ClassDesc.of("java.lang.System"), CD_PrintStream = ClassDesc.of("java.io.PrintStream");

    static ClassDesc jvmType(String t) { return t.equals("bool") ? CD_boolean : CD_int; }
    static MethodTypeDesc descriptor(Ir.IrFun fn) {
        return MethodTypeDesc.of(jvmType(fn.ret), fn.params.stream().map(p -> jvmType(p.type())).toList());
    }

    static byte[] emitClass(String className, List<Ir.IrFun> fns) {
        ClassDesc owner = ClassDesc.of(className);
        Map<String, Ir.IrFun> all = fns.stream().collect(Collectors.toMap(f -> f.name, f -> f));
        return ClassFile.of().build(owner, cls -> {
            cls.withFlags(ClassFile.ACC_PUBLIC | ClassFile.ACC_FINAL);
            for (Ir.IrFun fn : fns)                                            // every Mini function: a static method
                cls.withMethodBody(fn.name, descriptor(fn), ClassFile.ACC_PUBLIC | ClassFile.ACC_STATIC,
                        code -> new MethodEmitter(code, owner, fn, all).emit());
            cls.withMethodBody("main", MethodTypeDesc.of(CD_void, CD_String.arrayType()), ClassFile.ACC_PUBLIC | ClassFile.ACC_STATIC,
                    code -> code.invokestatic(owner, "main", MethodTypeDesc.of(CD_int)).pop().return_());   // java Primes runs Mini's main()
        });
    }

    static class MethodEmitter {
        private final CodeBuilder code;
        private final ClassDesc owner;
        private final Ir.IrFun fn;
        private final Map<String, Ir.IrFun> all;
        private final Map<String, Integer> slots = new LinkedHashMap<>();  // IR name -> local variable slot
        private final Map<String, Label> labels = new HashMap<>();

        MethodEmitter(CodeBuilder code, ClassDesc owner, Ir.IrFun fn, Map<String, Ir.IrFun> all) {
            this.code = code; this.owner = owner; this.fn = fn; this.all = all;
            for (Ir.Block b : fn.blocks) labels.put(b.label, code.newLabel());
            fn.params.forEach(p -> slot(p.name()));                          // parameters arrive in slots 0, 1, ...
        }

        private int slot(String name) { return slots.computeIfAbsent(name, k -> slots.size()); }
        private void load(Ir.Opnd o) {
            switch (o) {
                case Ir.K k -> code.loadConstant(k.value());
                case Ir.Vr v -> code.iload(slot(v.name()));
            }
        }

        void emit() {
            for (int n = 0; n < fn.blocks.size(); n++) {
                Ir.Block b = fn.blocks.get(n);
                String next = n + 1 < fn.blocks.size() ? fn.blocks.get(n + 1).label : null;
                code.labelBinding(labels.get(b.label));
                b.ins.forEach(this::ins);
                switch (b.term) {
                    case Ir.Jump j -> { if (!j.to().equals(next)) code.goto_(labels.get(j.to())); }   // fall through when we can
                    case Ir.Branch br -> {
                        load(br.cond());
                        if (br.t().equals(next)) code.ifeq(labels.get(br.f()));    // jump away on false, fall into the true block
                        else {
                            code.ifne(labels.get(br.t()));
                            if (!br.f().equals(next)) code.goto_(labels.get(br.f()));
                        }
                    }
                    case Ir.Ret r -> { load(r.value()); code.ireturn(); }
                }
            }
        }

        private void ins(Ir.Ins i) {
            switch (i) {
                case Ir.Copy c -> { load(c.src()); code.istore(slot(c.dst())); }
                case Ir.UnI u -> { load(u.a()); if (u.op().equals("-")) code.ineg(); else code.iconst_1().ixor(); }
                case Ir.BinI b -> {
                    load(b.a());
                    load(b.b());
                    switch (b.op()) {
                        case "+" -> code.iadd();
                        case "-" -> code.isub();
                        case "*" -> code.imul();
                        case "/" -> code.idiv();
                        case "%" -> code.irem();
                        default -> {                                         // a comparison: branch, then push 1 or 0
                            Label yes = code.newLabel(), done = code.newLabel();
                            switch (b.op()) {
                                case "==" -> code.if_icmpeq(yes);
                                case "!=" -> code.if_icmpne(yes);
                                case "<" -> code.if_icmplt(yes);
                                case "<=" -> code.if_icmple(yes);
                                case ">" -> code.if_icmpgt(yes);
                                default -> code.if_icmpge(yes);
                            }
                            code.iconst_0().goto_(done).labelBinding(yes).iconst_1().labelBinding(done);
                        }
                    }
                    code.istore(slot(b.dst()));
                }
                case Ir.CallI c -> {
                    c.args().forEach(this::load);
                    code.invokestatic(owner, c.fn(), descriptor(all.get(c.fn())));
                    code.istore(slot(c.dst()));
                }
                case Ir.PrintI p -> {
                    code.getstatic(CD_System, "out", CD_PrintStream);
                    load(p.a());
                    code.invokevirtual(CD_PrintStream, "println", MethodTypeDesc.of(CD_void, p.bool() ? CD_boolean : CD_int));
                }
            }
        }
    }
}
