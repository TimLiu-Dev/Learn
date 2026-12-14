import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CostTest {
    @Test fun `each scalar field costs one`() {
        assertEquals(2, cost(parse("{ title year }"), emptyMap()))
    }

    @Test fun `an object field costs itself plus its selection`() {
        assertEquals(4, cost(parse("{ book { title author { name } } }"), emptyMap()))
    }

    @Test fun `a list multiplies everything beneath it`() {
        assertEquals(40, cost(parse("{ books { title author { name } } }"), mapOf("books" to 10)))
    }

    @Test fun `nested lists multiply together`() {
        val q = parse("{ authors { books { title } } }")
        assertEquals("10 authors x (1 + 20 books x 2)", 410, cost(q, mapOf("authors" to 10, "books" to 20)))
    }

    @Test fun `allowed compares the cost with the limit`() {
        val q = parse("{ authors { books { title } } }")
        val sizes = mapOf("authors" to 10, "books" to 20)
        assertTrue(allowed(q, sizes, 410))
        assertFalse(allowed(q, sizes, 409))
    }
}
