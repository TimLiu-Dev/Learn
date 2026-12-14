import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout.ADDRESS
import java.lang.foreign.ValueLayout.JAVA_LONG

fun main() {
    val linker = Linker.nativeLinker()
    // size_t strlen(const char *s);  size_t is 64 bits here, so JAVA_LONG
    val strlen = linker.downcallHandle(
        linker.defaultLookup().findOrThrow("strlen"),
        FunctionDescriptor.of(JAVA_LONG, ADDRESS))

    Arena.ofConfined().use { arena ->
        for (s in listOf("Hello", "naïve", "日本")) {
            val cString: MemorySegment = arena.allocateFrom(s)   // UTF-8 bytes + '\0'
            val n = strlen.invokeExact(cString) as Long
            println("strlen(\"$s\") = $n   (Kotlin length ${s.length})")
        }
    }
}
