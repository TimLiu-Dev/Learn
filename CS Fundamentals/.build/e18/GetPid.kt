import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.ValueLayout.JAVA_INT

fun main() {
    val linker = Linker.nativeLinker()
    // pid_t getpid(void);  pid_t is a 32-bit int on macOS and Linux
    val getpid = linker.downcallHandle(
        linker.defaultLookup().findOrThrow("getpid"),
        FunctionDescriptor.of(JAVA_INT))
    val pid = getpid.invokeExact() as Int
    println("getpid() = $pid, ProcessHandle says ${ProcessHandle.current().pid()}")
}
