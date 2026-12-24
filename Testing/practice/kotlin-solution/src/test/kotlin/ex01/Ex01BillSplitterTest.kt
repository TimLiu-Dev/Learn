package ex01

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class Ex01BillSplitterTest {

    private val splitter = BillSplitter()

    @Test
    fun `splits the bill evenly`() {
        // Arrange
        val totalCents = 9000

        // Act
        val share = splitter.perPerson(totalCents, people = 3)

        // Assert
        assertThat(share).isEqualTo(3000)
    }

    @Test
    fun `adds the tip before splitting`() {
        val share = splitter.perPerson(totalCents = 10_000, people = 2, tipPercent = 10)

        assertThat(share).isEqualTo(5500)
    }

    @Test
    fun `rounds up to a whole cent when the bill does not divide evenly`() {
        val share = splitter.perPerson(totalCents = 1000, people = 3)

        assertThat(share).isEqualTo(334)
    }

    @Test
    fun `one person pays everything`() {
        val share = splitter.perPerson(totalCents = 1250, people = 1)

        assertThat(share).isEqualTo(1250)
    }

    @Test
    fun `an empty bill costs nothing`() {
        val share = splitter.perPerson(totalCents = 0, people = 4)

        assertThat(share).isEqualTo(0)
    }

    @Test
    fun `rejects zero people`() {
        assertThatThrownBy { splitter.perPerson(totalCents = 1000, people = 0) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("at least one person")
    }

    @Test
    fun `rejects a negative total`() {
        assertThatThrownBy { splitter.perPerson(totalCents = -1, people = 2) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("negative")
    }
}
