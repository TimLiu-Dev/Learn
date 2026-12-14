import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.ValueLayout.JAVA_INT

fun main() {
    val linker = Linker.nativeLinker()
    val getpid = linker.downcallHandle(linker.defaultLookup().findOrThrow("getpid"), FunctionDescriptor.of(JAVA_INT))
    val pid = getpid.invokeExact()          // no cast: the call site is typed ()Object
    println(pid)
}
