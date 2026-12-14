import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;

public class Strlen {
    public static void main(String[] args) throws Throwable {
        Linker linker = Linker.nativeLinker();
        // size_t strlen(const char *s);  size_t is 64 bits here, so JAVA_LONG
        MethodHandle strlen = linker.downcallHandle(
            linker.defaultLookup().findOrThrow("strlen"),
            FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));

        try (Arena arena = Arena.ofConfined()) {
            for (String s : new String[] {"Hello", "naïve", "日本"}) {
                MemorySegment cString = arena.allocateFrom(s);   // UTF-8 bytes + '\0'
                long n = (long) strlen.invokeExact(cString);
                System.out.println("strlen(\"" + s + "\") = " + n + "   (Java length " + s.length() + ")");
            }
        }
    }
}
