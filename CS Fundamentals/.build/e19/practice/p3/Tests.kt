import org.junit.Assert.assertEquals
import org.junit.Test

class Leb128Test {
    @Test fun `small numbers take one byte`() {
        assertEquals(listOf(0), encode(0))
        assertEquals(listOf(0x7f), encode(127))
    }

    @Test fun `128 needs a second byte`() {
        assertEquals(listOf(0x80, 0x01), encode(128))
    }

    @Test fun `a three-byte number`() {
        assertEquals(listOf(0xE5, 0x8E, 0x26), encode(624485))
    }

    @Test fun `decode returns the value and where the next field starts`() {
        // a section header: id 10 (code), then its size 85062 as LEB128, then more bytes
        val bytes = listOf(10) + encode(85062) + listOf(0x99)
        assertEquals("85062 is three bytes, so the next field is at index 4", 85062L to 4, decode(bytes, 1))
    }

    @Test fun `round trip`() {
        for (n in listOf(0L, 1L, 63L, 64L, 127L, 128L, 16383L, 16384L, 1L shl 35, Long.MAX_VALUE)) {
            assertEquals("round trip of $n", n to encode(n).size, decode(encode(n), 0))
        }
    }
}
