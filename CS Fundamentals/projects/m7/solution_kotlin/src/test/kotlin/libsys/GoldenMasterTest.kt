package libsys

import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Path
import kotlin.io.path.readLines
import kotlin.io.path.writeText
import kotlin.test.assertEquals
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * The golden master, now in-process: with no static state left, run() can be called again and
 * again in one JVM. The approved outputs are the legacy's, re-recorded once after each deliberate
 * bug fix (PR 9 and PR 10 in solution_notes.md) and reviewed as a diff.
 */
class GoldenMasterTest {

    @TempDir
    lateinit var tmp: Path

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = ["small_01", "small_02", "edge_boundaries", "edge_ties", "medium_1001", "medium_1002", "medium_1003"])
    fun `matches the approved output`(name: String) {
        val input = tmp.resolve("$name.csv")
        input.writeText(resource("golden/inputs/$name.csv"))
        val today = input.readLines().first().removePrefix("# --today ").trim()

        val buf = ByteArrayOutputStream()
        run(arrayOf("--today", today, input.toString()), PrintStream(buf, true, Charsets.UTF_8))

        assertEquals(resource("golden/approved/$name.out"), buf.toString(Charsets.UTF_8))
    }

    private fun resource(path: String): String =
        javaClass.classLoader.getResourceAsStream(path)?.use { it.readAllBytes().toString(Charsets.UTF_8) }
            ?: error("missing test resource $path")
}
