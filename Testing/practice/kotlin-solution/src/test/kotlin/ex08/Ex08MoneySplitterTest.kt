package ex08

import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class Ex08MoneySplitterTest {

    private val splitter = MoneySplitter()
    private val amounts = Arb.long(0L..1_000_000L)
    private val partCounts = Arb.int(1..50)

    @Test
    fun `no cent is lost or invented`() = runTest {
        checkAll(amounts, partCounts) { total, parts ->
            assertThat(splitter.split(total, parts).sum()).isEqualTo(total)
        }
    }

    @Test
    fun `there are as many shares as parts`() = runTest {
        checkAll(amounts, partCounts) { total, parts ->
            assertThat(splitter.split(total, parts)).hasSize(parts)
        }
    }

    @Test
    fun `shares differ by one cent at most, and the bigger ones come first`() = runTest {
        checkAll(amounts, partCounts) { total, parts ->
            val shares = splitter.split(total, parts)
            assertThat(shares.first() - shares.last()).isBetween(0, 1)
            assertThat(shares).isEqualTo(shares.sortedDescending())
        }
    }

    // One plain example next to the properties shows a reader what the code does.
    @Test
    fun `100 cents in 3 parts`() {
        assertThat(splitter.split(100, 3)).containsExactly(34, 33, 33)
    }

    @Test
    fun `rejects a negative total and zero parts`() {
        assertThatThrownBy { splitter.split(-1, 3) }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { splitter.split(100, 0) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("at least one part")
    }
}
