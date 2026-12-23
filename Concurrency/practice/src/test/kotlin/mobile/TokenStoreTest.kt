package mobile

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.*

class TokenStoreTest {
    @Test fun `ten failures cause one refresh`() = runTest {
        var refreshes = 0
        val store = TokenStore("T1") { delay(100); "T${++refreshes + 1}" }
        val tokens = List(10) { async { store.tokenAfter401("T1") } }.awaitAll()
        assertEquals(1, refreshes)
        assertEquals(setOf("T2"), tokens.toSet())
    }

    @Test fun `the new token can expire later`() = runTest {
        var refreshes = 0
        val store = TokenStore("T1") { "T${++refreshes + 1}" }
        assertEquals("T2", store.tokenAfter401("T1"))
        assertEquals("T2", store.tokenAfter401("T1"))
        assertEquals("T3", store.tokenAfter401("T2"))
    }

    @Test fun `a failed refresh does not lock everyone out`() = runTest {
        var calls = 0
        val store = TokenStore("T1") { if (++calls == 1) throw IOException("offline") else "T2" }
        assertFailsWith<IOException> { store.tokenAfter401("T1") }
        assertEquals("T2", store.tokenAfter401("T1"))
    }
}
