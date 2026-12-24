package ex08

import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Exercise 8. The code under test: production/src/main/kotlin/ex08/MoneySplitter.kt */
class Ex08MoneySplitterTest {

    private val splitter = MoneySplitter()
    private val amounts = Arb.long(0L..1_000_000L)
    private val partCounts = Arb.int(1..50)

    // Worked example: checkAll runs the block 1000 times with random values.
    // A property is a sentence that is true for every input. You do not need to know the exact answer.
    @Test
    fun `there are as many shares as parts`() = runTest {
        checkAll(amounts, partCounts) { total, parts ->
            assertThat(splitter.split(total, parts)).hasSize(parts)
        }
    }

    // TODO two more properties:
    //  - no cent is lost or invented
    //  - shares differ by one cent at most, and the bigger ones come first

    // TODO plain tests:
    //  - 100 cents in 3 parts, as an example for the reader
    //  - a negative total and zero parts are rejected
}
