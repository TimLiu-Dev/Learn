package libsys

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Characterisation tests: they pin what CsvUtil.parseLine does TODAY, quirks included.
 * The class comment says "RFC 4180"; these tests say what is actually true. If you replace
 * the parser, these must still pass (or you change them on purpose, in their own commit).
 *
 * Interop (L9): CsvUtil is Java, so Kotlin sees parseLine as returning Array<String!>! (a
 * platform type: Kotlin doesn't know if it can be null). toList() gives us List<String>.
 */
class CsvUtilTest {

    @Test
    fun `quoted fields keep their commas`() {
        assertEquals(
            listOf("2025-01-03", "JOIN", "M001", "Lovelace, Ada", "STANDARD"),
            CsvUtil.parseLine("2025-01-03,JOIN,M001,\"Lovelace, Ada\",STANDARD").toList(),
        )
    }

    @Test
    fun `every field is trimmed, even inside quotes`() {
        assertEquals(listOf("a", "b", "c"), CsvUtil.parseLine(" a ,\" b \", c").toList())
    }

    @Test
    fun `an unclosed quote swallows the rest of the line`() {
        // RFC 4180 would call this an error; the legacy just keeps going.
        assertEquals(listOf("x", "Unclosed, quote"), CsvUtil.parseLine("x,\"Unclosed, quote").toList())
    }
}
