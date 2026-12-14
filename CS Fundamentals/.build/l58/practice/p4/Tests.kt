import org.junit.Assert.assertEquals
import org.junit.Test

class ReplayTest {
    private val log = listOf(
        Lent("C-1", "ada"),
        Lent("C-2", "alan"),
        Returned("C-1", 75),
        Lent("C-1", "alan"),
        Withdrawn("C-3"),
        Returned("C-1", 25),
        Lent("C-3", "ada"),
    )

    @Test fun `nothing happened, nothing is out`() {
        assertEquals(emptyMap<String, String>(), whoHas(emptyList()))
        assertEquals(emptyMap<String, Long>(), feesByMember(emptyList()))
    }

    @Test fun `the whole log gives today's loans`() {
        assertEquals(mapOf("C-2" to "alan", "C-3" to "ada"), whoHas(log))
    }

    @Test fun `replaying a prefix gives the past`() {
        assertEquals("after event 4", mapOf("C-2" to "alan", "C-1" to "alan"), whoHas(log.take(4)))
        assertEquals("after event 2", mapOf("C-1" to "ada", "C-2" to "alan"), whoHas(log.take(2)))
    }

    @Test fun `each fee goes to whoever had the copy then`() {
        assertEquals(mapOf("ada" to 75L, "alan" to 25L), feesByMember(log))
    }

    @Test fun `a withdrawn copy is no longer out`() {
        assertEquals(emptyMap<String, String>(), whoHas(listOf(Lent("C-9", "ada"), Withdrawn("C-9"))))
    }
}
