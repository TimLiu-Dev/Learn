package ex01

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** Exercise 1. The code under test: production/src/main/kotlin/ex01/BillSplitter.kt */
class Ex01BillSplitterTest {

    private val splitter = BillSplitter()

    // Two worked examples. Read them, then write the tests from the list.
    @Test
    fun `splits the bill evenly`() {
        // Arrange: prepare what the test needs
        val totalCents = 9000

        // Act: call the code once
        val share = splitter.perPerson(totalCents, people = 3)

        // Assert: compare with a value you worked out yourself, not with a copy of the formula
        assertThat(share).isEqualTo(3000)
    }

    @Test
    fun `rejects zero people`() {
        assertThatThrownBy { splitter.perPerson(totalCents = 1000, people = 0) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("at least one person")
    }

    // TODO one test for each:
    //  - a tip is added before splitting
    //  - a bill that does not divide evenly is rounded up (which amounts show the difference?)
    //  - one person pays everything
    //  - a bill of 0 cents is allowed
    //  - a negative bill is rejected
}
