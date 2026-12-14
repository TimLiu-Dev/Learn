import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

public class GetPid {
    public static void main(String[] args) throws Throwable {
        Linker linker = Linker.nativeLinker();
        // pid_t getpid(void);  pid_t is a 32-bit int on macOS and Linux
        MethodHandle getpid = linker.downcallHandle(
            linker.defaultLookup().findOrThrow("getpid"),
            FunctionDescriptor.of(ValueLayout.JAVA_INT));
        int pid = (int) getpid.invokeExact();
        System.out.println("getpid() = " + pid + ", ProcessHandle says " + ProcessHandle.current().pid());
    }
}
