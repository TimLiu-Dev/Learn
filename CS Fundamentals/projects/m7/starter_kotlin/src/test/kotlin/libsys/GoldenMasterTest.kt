package libsys

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readLines
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.api.io.TempDir

/**
 * Golden master (Feathers: a characterisation test at the edge of the program).
 * Runs the WHOLE program in a fresh JVM, exactly as the batch scheduler would, and compares
 * stdout byte for byte with an output recorded from the legacy. A separate process means the
 * legacy's static state can't leak from one test into the next.
 *
 * This example FAILS on the untouched legacy: the program still reads the system clock in
 * a few places, so its output changes from day to day. Milestone 1 is to make it pass.
 * Then turn it into a parameterised test over every file in golden/inputs.
 */
class GoldenMasterTest {

    @TempDir
    lateinit var tmp: Path

    @Test
    fun `small_01 matches the recorded output`() = assertGolden("small_01")

    private fun assertGolden(name: String) {
        // Keep the file name: the program prints it in its header.
        val input = tmp.resolve("$name.csv")
        input.writeText(resource("golden/inputs/$name.csv"))
        val today = input.readLines().first().removePrefix("# --today ").trim()
        val expected = resource("golden/legacy/$name.out")

        val actual = runBatch("--today", today, input.toString())

        assertEquals(expected, actual, "stdout of libbatch --today $today $name.csv")
    }

    companion object {
        /** Runs libsys.Main (still Java) in a child JVM on this test's classpath and returns its stdout. */
        fun runBatch(vararg args: String): String {
            val java = ProcessHandle.current().info().command().orElse("java")
            val cmd = listOf(java, "-Dstdout.encoding=UTF-8", "-cp", System.getProperty("java.class.path"), "libsys.Main") + args
            val p = ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.DISCARD).start()
            val out = p.inputStream.readAllBytes().toString(Charsets.UTF_8)
            p.waitFor()
            return out
        }

        fun resource(path: String): String =
            GoldenMasterTest::class.java.classLoader.getResourceAsStream(path)
                ?.use { it.readAllBytes().toString(Charsets.UTF_8) }
                ?: error("missing test resource $path")
    }
}
