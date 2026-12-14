import org.junit.Assert.assertEquals
import org.junit.Test

class JoinOrderTest {
    // m: members WHERE city = 7 (100 left), l: loans, b: books WHERE genre = 3 (250 left)
    private val rows = mapOf("m" to 100.0, "l" to 200_000.0, "b" to 250.0)
    private val edges = listOf(Edge("l", "m", 10_000.0, 10_000.0),     // l.member_id = m.id
                               Edge("l", "b", 5_000.0, 5_000.0))       // l.book_id = b.id

    @Test fun `one join predicate divides by the larger distinct count`() {
        assertEquals(2_000.0, joinEstimate(100.0, 200_000.0, listOf(Edge("m", "l", 10_000.0, 2_000.0))), 1e-9)
    }

    @Test fun `no predicate is a cross product`() {
        assertEquals(25_000.0, joinEstimate(100.0, 250.0, emptyList()), 1e-9)
    }

    @Test fun `two predicates divide twice`() {
        assertEquals(100.0, joinEstimate(25_000.0, 200_000.0, edges), 1e-9)
    }

    @Test fun `cost adds up every intermediate result`() {
        assertEquals("m l b: 2000 then 100", 2_100.0, cost(listOf("m", "l", "b"), rows, edges), 1e-9)
        assertEquals("m b l: cross product 25000 first", 25_100.0, cost(listOf("m", "b", "l"), rows, edges), 1e-9)
    }

    @Test fun `the cheapest order starts small and avoids the cross product`() {
        assertEquals(listOf("m", "l", "b"), cheapest(rows, edges))
    }

    @Test fun `a very selective books filter changes the answer`() {
        val fewBooks = rows + ("b" to 2.0)                              // WHERE b.id = 4242, say
        assertEquals("first join should pair loans with the 2 books", setOf("b", "l"), cheapest(fewBooks, edges).take(2).toSet())
    }
}
