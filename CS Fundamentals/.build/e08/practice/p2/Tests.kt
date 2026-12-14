import org.junit.Assert.*
import org.junit.Test

class HamtGetTest {
    @Test fun `finds keys in a sparse root`() {
        var m = empty<Int, String>()
        for (k in listOf(7, 1, 5, 4)) m = put(m, k, "v$k")        // Int keys hash to themselves: slots 1, 4, 5, 7
        assertEquals("v5", get(m, 5))
        assertEquals("v7", get(m, 7))
        assertEquals("v1", get(m, 1))
    }

    @Test fun `a zero bit means the key is absent`() {
        var m = empty<Int, String>()
        for (k in listOf(7, 1, 5, 4)) m = put(m, k, "v$k")
        assertNull(get(m, 3))
        assertNull(get(empty<Int, String>(), 3))
    }

    @Test fun `same slot but another key is a miss`() {
        val m = put(empty<Int, String>(), 1, "one")
        assertNull("33 shares slot 1 at the root with key 1", get(m, 33))
    }

    @Test fun `walks down through branches`() {
        var m = empty<String, Int>()
        for (i in 0 until 2000) m = put(m, "k$i", i)
        for (i in listOf(0, 1, 999, 1999)) assertEquals(i, get(m, "k$i"))
        assertNull(get(m, "k2000"))
    }

    @Test fun `equal hashes still find the right key`() {
        val m = put(put(empty<String, Int>(), "Aa", 1), "BB", 2)   // both hash to 2112
        assertEquals(1, get(m, "Aa"))
        assertEquals(2, get(m, "BB"))
    }
}
