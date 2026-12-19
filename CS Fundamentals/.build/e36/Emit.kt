// The back end: IR -> a real JVM class file, written with the JDK's ClassFile API (java.lang.classfile, final in JDK 24).
import java.lang.classfile.ClassFile
import java.lang.classfile.CodeBuilder
import java.lang.classfile.Label
import java.lang.constant.ClassDesc
import java.lang.constant.ConstantDescs.CD_String
import java.lang.constant.ConstantDescs.CD_boolean
import java.lang.constant.ConstantDescs.CD_int
import java.lang.constant.ConstantDescs.CD_void
import java.lang.constant.MethodTypeDesc

val CD_System: ClassDesc = ClassDesc.of("java.lang.System")
val CD_PrintStream: ClassDesc = ClassDesc.of("java.io.PrintStream")

fun jvmType(t: String): ClassDesc = if (t == "bool") CD_boolean else CD_int
fun descriptor(fn: IrFun): MethodTypeDesc = MethodTypeDesc.of(jvmType(fn.ret), fn.params.map { jvmType(it.type) })

fun emitClass(className: String, fns: List<IrFun>): ByteArray {
    val owner = ClassDesc.of(className)
    return ClassFile.of().build(owner) { cls ->
        cls.withFlags(ClassFile.ACC_PUBLIC or ClassFile.ACC_FINAL)
        for (fn in fns)                                                   // every Mini function: a static method
            cls.withMethodBody(fn.name, descriptor(fn), ClassFile.ACC_PUBLIC or ClassFile.ACC_STATIC) { code ->
                MethodEmitter(code, owner, fn, fns.associateBy { it.name }).emit()
            }
        cls.withMethodBody("main", MethodTypeDesc.of(CD_void, CD_String.arrayType()), ClassFile.ACC_PUBLIC or ClassFile.ACC_STATIC) { code ->
            code.invokestatic(owner, "main", MethodTypeDesc.of(CD_int)).pop().return_()   // java Primes runs Mini's main()
        }
    }
}

class MethodEmitter(private val code: CodeBuilder, private val owner: ClassDesc, private val fn: IrFun, private val all: Map<String, IrFun>) {
    private val slots = LinkedHashMap<String, Int>()                      // IR name -> local variable slot
    private val labels: Map<String, Label> = fn.blocks.associate { it.label to code.newLabel() }

    init { fn.params.forEach { slot(it.name) } }                          // parameters arrive in slots 0, 1, ...

    private fun slot(name: String) = slots.getOrPut(name) { slots.size }
    private fun load(o: Opnd) { when (o) { is K -> code.loadConstant(o.value); is Vr -> code.iload(slot(o.name)) } }

    fun emit() {
        fn.blocks.forEachIndexed { n, b ->
            val next = fn.blocks.getOrNull(n + 1)?.label
            code.labelBinding(labels.getValue(b.label))
            b.ins.forEach(::ins)
            when (val t = b.term!!) {
                is Jump -> if (t.to != next) code.goto_(labels.getValue(t.to))   // fall through when we can
                is Branch -> {
                    load(t.cond)
                    if (t.t == next) code.ifeq(labels.getValue(t.f))       // jump away on false, fall into the true block
                    else {
                        code.ifne(labels.getValue(t.t))
                        if (t.f != next) code.goto_(labels.getValue(t.f))
                    }
                }
                is Ret -> { load(t.value); code.ireturn() }
            }
        }
    }

    private fun ins(i: Ins) {
        when (i) {
            is Copy -> { load(i.src); code.istore(slot(i.dst)) }
            is UnI -> { load(i.a); if (i.op == "-") code.ineg() else code.iconst_1().ixor() }
            is BinI -> {
                load(i.a); load(i.b)
                when (i.op) {
                    "+" -> code.iadd(); "-" -> code.isub(); "*" -> code.imul(); "/" -> code.idiv(); "%" -> code.irem()
                    else -> {                                             // a comparison: branch, then push 1 or 0
                        val yes = code.newLabel(); val done = code.newLabel()
                        when (i.op) {
                            "==" -> code.if_icmpeq(yes); "!=" -> code.if_icmpne(yes); "<" -> code.if_icmplt(yes)
                            "<=" -> code.if_icmple(yes); ">" -> code.if_icmpgt(yes); else -> code.if_icmpge(yes)
                        }
                        code.iconst_0().goto_(done).labelBinding(yes).iconst_1().labelBinding(done)
                    }
                }
                code.istore(slot(i.dst))
            }
            is CallI -> {
                i.args.forEach(::load)
                code.invokestatic(owner, i.fn, descriptor(all.getValue(i.fn)))
                code.istore(slot(i.dst))
            }
            is PrintI -> {
                code.getstatic(CD_System, "out", CD_PrintStream)
                load(i.a)
                code.invokevirtual(CD_PrintStream, "println", MethodTypeDesc.of(CD_void, if (i.bool) CD_boolean else CD_int))
            }
        }
    }
}
