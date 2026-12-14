import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeoutTest {
    @Test fun `remaining time goes out in milliseconds`() {
        assertEquals("250m", timeoutHeader(1_250, 1_000))
    }

    @Test fun `no time left means no call`() {
        assertNull("deadline already passed", timeoutHeader(1_000, 1_200))
        assertNull("exactly at the deadline", timeoutHeader(1_000, 1_000))
    }

    @Test fun `more than 8 digits switches to a coarser unit, rounding down`() {
        assertEquals("123456S", timeoutHeader(123_456_789, 0))
        assertEquals("99999999m", timeoutHeader(99_999_999, 0))
    }

    @Test fun `every unit parses to nanoseconds`() {
        assertEquals(listOf(3_600_000_000_000L, 120_000_000_000L, 1_000_000_000L, 500_000_000L, 1_500_000L, 7L),
            listOf("1H", "2M", "1S", "500m", "1500u", "7n").map(::parseTimeout))
    }

    @Test fun `bad values are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { parseTimeout("123456789m") }
        assertThrows(IllegalArgumentException::class.java) { parseTimeout("10x") }
        assertThrows(IllegalArgumentException::class.java) { parseTimeout("S") }
    }

    @Test fun `a round trip never grants more time than was left`() {
        val header = timeoutHeader(500_000_123_456, 0)!!
        assertTrue("$header is too generous", parseTimeout(header) <= 500_000_123_456L * 1_000_000)
    }
}
