import java.io.File
import java.lang.classfile.Attributes
import java.lang.classfile.ClassFile
import java.lang.constant.ClassDesc
import java.lang.constant.ConstantDescs.CD_int
import java.lang.constant.MethodTypeDesc

fun main() {
    val fns = lowerAll(File("primes.mini").readText()).onEach { optimise(it) }
    val bytes = emitClass("Primes", fns)
    File("classes").mkdirs()
    File("classes/Primes.class").writeBytes(bytes)
    println("wrote classes/Primes.class, ${bytes.size} bytes")
    println("verifier errors: ${ClassFile.of().verify(bytes)}")

    val model = ClassFile.of().parse(bytes)                               // read our own class file back
    for (m in model.methods()) {
        val code = m.findAttribute(Attributes.code()).get()
        println("  ${m.methodName().stringValue()}${m.methodTypeSymbol().descriptorString()}  max_stack=${code.maxStack()} max_locals=${code.maxLocals()}")
    }

    val run = ProcessBuilder("java", "-cp", "classes", "Primes").redirectErrorStream(true).start()
    println("java -cp classes Primes:\n" + run.inputStream.bufferedReader().readText().trimEnd().prependIndent("  "))

    // Two hand-made broken methods. iadd needs two ints and gets one: the builder itself refuses.
    try {
        ClassFile.of().build(ClassDesc.of("Broken")) { cls ->
            cls.withMethodBody("f", MethodTypeDesc.of(CD_int), ClassFile.ACC_STATIC) { code -> code.iconst_1().iadd().ireturn() }
        }
    } catch (e: IllegalArgumentException) {
        println("builder: " + e.message!!.lines().first())
    }
    // ireturn of a null reference has the right stack depth but the wrong type: the verifier catches it.
    val wrongType = ClassFile.of().build(ClassDesc.of("Broken")) { cls ->
        cls.withMethodBody("g", MethodTypeDesc.of(CD_int), ClassFile.ACC_STATIC) { code -> code.aconst_null().ireturn() }
    }
    println("verifier: " + ClassFile.of().verify(wrongType).joinToString { it.message!!.lines().first() })
}
