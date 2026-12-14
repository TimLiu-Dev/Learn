import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PlanTest {
    private val port = listOf(
        Slice("controller", 3.0, listOf("wiring")),
        Slice("wiring", 2.0),
        Slice("test", 2.0, listOf("controller", "problem details")),
        Slice("problem details", 1.0, listOf("controller")),
    )

    @Test fun `every slice comes after what it needs`() {
        assertEquals(listOf("wiring", "controller", "problem details", "test"), plan(port))
    }

    @Test fun `independent slices keep their listed order`() {
        assertEquals(listOf("b", "a", "c"), plan(listOf(Slice("b", 1.0), Slice("a", 1.0), Slice("c", 1.0))))
    }

    @Test fun `a long chain is followed to the end`() {
        val chain = listOf(Slice("d", 1.0, listOf("c")), Slice("c", 1.0, listOf("b")), Slice("b", 1.0, listOf("a")), Slice("a", 1.0))
        assertEquals(listOf("a", "b", "c", "d"), plan(chain))
    }

    @Test fun `a slice bigger than a day must be split`() {
        val e = assertThrows(IllegalArgumentException::class.java) { plan(port + Slice("whole port", 12.0)) }
        assertEquals("split: whole port", e.message)
    }

    @Test fun `unknown needs and cycles are refused`() {
        val unknown = assertThrows(IllegalArgumentException::class.java) { plan(listOf(Slice("a", 1.0, listOf("ghost")))) }
        assertEquals("unknown: ghost", unknown.message)
        val cycle = assertThrows(IllegalArgumentException::class.java) {
            plan(listOf(Slice("a", 1.0, listOf("b")), Slice("b", 1.0, listOf("a"))))
        }
        assertEquals("cycle", cycle.message)
    }
}
