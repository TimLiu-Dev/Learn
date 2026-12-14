import org.junit.Assert.assertEquals
import org.junit.Test

class EntropyTest {
    @Test fun `one repeated character carries no information`() {
        assertEquals(0.0, entropy("aaaaaaaa"), 1e-9)
    }

    @Test fun `two equally likely characters need one bit each`() {
        assertEquals(1.0, entropy("abab"), 1e-9)
    }

    @Test fun `four equally likely characters need two bits each`() {
        assertEquals(2.0, entropy("abcdbcda"), 1e-9)
    }

    @Test fun `an uneven mix is between the extremes`() {
        // p(a) = 2/3, p(b) = 1/3: 0.918 bits per character
        assertEquals(0.918, entropy("aab"), 1e-3)
    }

    @Test fun `an empty string has entropy zero`() {
        assertEquals(0.0, entropy(""), 1e-9)
    }

    @Test fun `the order-0 bound rounds up to whole bytes`() {
        assertEquals("16 chars x 2 bits = 32 bits", 4, orderZeroBytes("abcd".repeat(4)))
        assertEquals("3 chars x 0.918 bits = 2.75 bits", 1, orderZeroBytes("aab"))
    }
}
