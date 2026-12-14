package clinic

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * Golden-master tests: the report for every provided log must stay byte-for-byte what the
 * untouched patient printed. This fails until you record the golden files (milestone 1).
 */
class GoldenTest {
    private val logs = (File("data/edge").listFiles()!!.toList() + File("data/small.log")).sortedBy { it.name }

    @Test
    fun `every report matches the untouched patient's`() {
        for (log in logs) {
            val golden = File("src/test/resources/golden/${log.nameWithoutExtension}.expected")
            if (!golden.exists()) {
                fail(
                    "No golden file ${golden.path} yet. Before changing any code, record what the untouched " +
                        "patient prints:\n  mkdir -p src/test/resources/golden\n  for f in data/small.log data/edge/*.log; " +
                        "do build/install/logreport/bin/logreport \"\$f\" > src/test/resources/golden/\$(basename \"\$f\" .log).expected; done"
                )
            }
            assertEquals(golden.readText(), runReport(log), "report for ${log.path}")
        }
    }
}
