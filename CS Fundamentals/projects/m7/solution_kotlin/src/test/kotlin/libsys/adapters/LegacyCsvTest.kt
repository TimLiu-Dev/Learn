package libsys.adapters

import kotlin.test.Test
import kotlin.test.assertEquals

/** The characterisation tests the legacy CsvUtil had. The parser stayed Java; the tests moved to Kotlin. */
class LegacyCsvTest {

    @Test
    fun `quoted fields keep their commas`() {
        assertEquals(
            listOf("2025-01-03", "JOIN", "M001", "Lovelace, Ada", "STANDARD"),
            LegacyCsv.fields("2025-01-03,JOIN,M001,\"Lovelace, Ada\",STANDARD"),
        )
    }

    @Test
    fun `doubled quotes inside quotes are one quote`() {
        assertEquals(listOf("Jo \"JJ\" Brown"), LegacyCsv.fields("\"Jo \"\"JJ\"\" Brown\""))
    }

    @Test
    fun `every field is trimmed, even inside quotes`() {
        assertEquals(listOf("a", "b", "c"), LegacyCsv.fields(" a ,\" b \", c"))
    }

    @Test
    fun `an unclosed quote swallows the rest of the line`() {
        assertEquals(listOf("x", "Unclosed, quote"), LegacyCsv.fields("x,\"Unclosed, quote"))
    }
}
