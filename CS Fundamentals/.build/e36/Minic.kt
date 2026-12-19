// minic: the whole compiler. Source file in, verified class file out.
//   usage: Minic file.mini [--no-opt]
import java.io.File
import java.lang.classfile.ClassFile
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    val file = File(args[0])
    val className = file.nameWithoutExtension.replaceFirstChar { it.uppercase() }
    val fns = try {
        lowerAll(file.readText())                                         // parse, check, lower
    } catch (e: CompileError) {
        System.err.println(e.message)
        exitProcess(1)
    }
    if ("--no-opt" !in args) fns.forEach { println(optimise(it)) }
    val bytes = emitClass(className, fns)
    val errors = ClassFile.of().verify(bytes)
    check(errors.isEmpty()) { "generated code failed verification: $errors" }
    File("classes").mkdirs()
    File("classes/$className.class").writeBytes(bytes)
    println("classes/$className.class: ${bytes.size} bytes, verified")
}
