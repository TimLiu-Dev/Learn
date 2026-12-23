package mobile

import kotlinx.coroutines.*
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ImageLoaderTest {
    private var started = 0
    private var cancelled = 0
    private var active = 0
    private var peak = 0

    private suspend fun fakeDownload(url: String): String {
        started++; active++; peak = maxOf(peak, active)
        try { delay(100); return "img-$url" }
        catch (e: CancellationException) { cancelled++; throw e }
        finally { active-- }
    }

    private fun CoroutineScope.loader(cacheSize: Int = 10) = ImageLoader(this, 3, cacheSize, ::fakeDownload)

    @Test fun `same url is downloaded once`() = runTest {
        val loader = backgroundScope.loader()
        assertEquals(List(5) { "img-a" }, List(5) { async { loader.load("a") } }.awaitAll())
        loader.load("a")
        assertEquals(1, started)
    }

    @Test fun `never more than three downloads at once`() = runTest {
        val loader = backgroundScope.loader()
        List(20) { async { loader.load("u$it") } }.awaitAll()
        assertEquals(20, started)
        assertEquals(3, peak)
    }

    @Test fun `one row leaving does not hurt the other`() = runTest {
        val loader = backgroundScope.loader()
        val rowA = launch { loader.load("a") }
        val rowB = async { loader.load("a") }
        runCurrent()
        rowA.cancel()
        assertEquals("img-a", rowB.await())
        assertEquals(1 to 0, started to cancelled)
    }

    @Test fun `the last row leaving cancels the download`() = runTest {
        val loader = backgroundScope.loader()
        val rows = List(2) { launch { loader.load("a") } }
        runCurrent()
        rows.forEach { it.cancel() }
        runCurrent()
        assertEquals(1 to 1, started to cancelled)
        assertEquals("img-a", loader.load("a")) // a later visit starts again
    }

    @Test fun `failures are not cached and hurt nobody else`() = runTest {
        var calls = 0
        val loader = ImageLoader(backgroundScope, 3, 10) { if (it == "bad" && ++calls == 1) error("500") else it }
        assertFailsWith<IllegalStateException> { loader.load("bad") }
        assertEquals("bad", loader.load("bad"))
        assertEquals("good", loader.load("good"))
    }

    @Test fun `the cache keeps the most recently used`() = runTest {
        val loader = backgroundScope.loader(cacheSize = 2)
        for (u in listOf("a", "b", "a", "c", "a", "b")) loader.load(u)
        assertEquals(4, started) // a, b, c, and b again
    }
}
