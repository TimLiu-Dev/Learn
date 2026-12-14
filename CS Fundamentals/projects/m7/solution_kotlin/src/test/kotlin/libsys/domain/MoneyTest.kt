package libsys.domain

import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class MoneyTest {

    @ParameterizedTest(name = "\"{0}\" is {1} cents")
    @CsvSource("4.35, 435", "0.29, 29", "1.15, 115", "16.10, 1610", "0.07, 7", "1.5, 150", "7, 700", "0.00, 0")
    fun `parses decimal amounts exactly`(text: String, cents: Long) {
        // The legacy bug: (long) (Double.parseDouble("4.35") * 100) == 434.
        assertEquals(Money(cents), Money.parse(text))
    }

    @ParameterizedTest
    @ValueSource(strings = ["-5", "1.234", "abc", "$3", "1,50", "", ".5", "5."])
    fun `rejects anything but digits and up to two decimals`(text: String) {
        assertNull(Money.parse(text), text)
    }

    @ParameterizedTest(name = "{0} cents prints as {1}")
    @CsvSource("1234, 12.34", "5, 0.05", "-5, -0.05", "-120, -1.20", "0, 0.00", "100, 1.00")
    fun `formats like the reports`(cents: Long, text: String) {
        assertEquals(text, Money(cents).toString())
    }
}
