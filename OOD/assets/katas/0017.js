window.KOTLIN_KATAS = window.KOTLIN_KATAS || {};
window.KOTLIN_KATAS['0017'] = {
  starter: String.raw`
import kotlinx.coroutines.*

class Image(val url: String, val bytes: Int)

fun interface Fetcher { suspend fun fetch(url: String): Image }

// A view that can be recycled: it remembers its current request.
interface ImageTarget {
    var request: Job?
    fun show(image: Image)
}

// scope belongs to the app, not a screen, and contains a SupervisorJob.
class ImageLoader(private val scope: CoroutineScope, private val fetcher: Fetcher, private val maxBytes: Int) {
    // load: memory first. Callers asking for the same url at once share one fetch.
    // load: a cancelled caller must not cancel the others. Failures are not cached.
    // load: memory holds at most maxBytes; the least recently used image goes first.
    suspend fun load(url: String): Image = TODO()

    // bind: main thread only. The newest url wins; an old one must never appear in the target.
    fun bind(target: ImageTarget, url: String) { TODO() }
}
`,
  solution: String.raw`
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class Image(val url: String, val bytes: Int)

fun interface Fetcher { suspend fun fetch(url: String): Image }

interface ImageTarget {
    var request: Job?
    fun show(image: Image)
}

class ImageLoader(private val scope: CoroutineScope, private val fetcher: Fetcher, private val maxBytes: Int) {
    private val lock = Mutex() // guards the three fields below; never held during a fetch
    private val memory = LinkedHashMap<String, Image>(16, 0.75f, true) // access order = LRU
    private var usedBytes = 0
    private val inFlight = HashMap<String, Deferred<Image>>()

    suspend fun load(url: String): Image {
        val request = lock.withLock {
            memory[url]?.let { return it }
            // Runs in the loader's scope, so cancelling one caller leaves the fetch alive.
            inFlight.getOrPut(url) { scope.async { fetchAndStore(url) } }
        }
        return request.await()
    }

    private suspend fun fetchAndStore(url: String): Image {
        var image: Image? = null
        try {
            return fetcher.fetch(url).also { image = it }
        } finally {
            // One locked step: nobody can see the url in neither map after a success.
            withContext(NonCancellable) {
                lock.withLock {
                    inFlight.remove(url)
                    image?.let(::remember)
                }
            }
        }
    }

    private fun remember(image: Image) {
        if (image.bytes > maxBytes) return
        memory[image.url] = image
        usedBytes += image.bytes
        val oldest = memory.values.iterator()
        while (usedBytes > maxBytes) {
            usedBytes -= oldest.next().bytes
            oldest.remove()
        }
    }

    fun bind(target: ImageTarget, url: String) {
        target.request?.cancel()
        target.request = scope.launch {
            val image = load(url)
            ensureActive()
            target.show(image)
        }
    }
}
`,
  tests: String.raw`
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class FakeNet(val bytes: Int = 10) : Fetcher {
    val calls = AtomicInteger()
    val gates = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
    var failNext = false
    override suspend fun fetch(url: String): Image {
        calls.incrementAndGet()
        gates[url]?.await()
        if (failNext) { failNext = false; throw java.io.IOException("offline") }
        return Image(url, bytes)
    }
}

fun imageTest(name: String, net: FakeNet = FakeNet(), maxBytes: Int = 100, block: suspend CoroutineScope.(ImageLoader, FakeNet) -> Unit) = test(name) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    try { runBlocking { withTimeout(3000) { block(ImageLoader(scope, net, maxBytes), net) } } } finally { scope.cancel() }
}

fun main() {
    imageTest("A second load comes from memory") { loader, net ->
        expectTrue(loader.load("a") === loader.load("a"), "same image")
        expectEquals(1, net.calls.get(), "fetches")
    }
    imageTest("Callers at the same time share one fetch") { loader, net ->
        val gate = CompletableDeferred<Unit>(); net.gates["a"] = gate
        val callers = List(20) { async { loader.load("a") } }
        delay(50); gate.complete(Unit)
        callers.awaitAll()
        expectEquals(1, net.calls.get(), "fetches")
    }
    imageTest("Cancelling one caller does not cancel the rest") { loader, net ->
        val gate = CompletableDeferred<Unit>(); net.gates["a"] = gate
        val first = launch { loader.load("a") }
        delay(50)
        val second = async { loader.load("a") }
        delay(50); first.cancelAndJoin(); gate.complete(Unit)
        expectEquals("a", second.await().url)
        expectEquals(1, net.calls.get(), "fetches")
    }
    imageTest("A failure is reported and the next load retries") { loader, net ->
        net.failNext = true
        var failed = false
        try { loader.load("a") } catch (e: java.io.IOException) { failed = true }
        expectTrue(failed, "the first load should throw IOException")
        expectEquals("a", loader.load("a").url)
    }
    imageTest("Memory evicts the least recently used image", FakeNet(bytes = 40)) { loader, net ->
        loader.load("a"); loader.load("b"); loader.load("a"); loader.load("c")
        loader.load("a")
        expectEquals(3, net.calls.get(), "a stays in memory")
        loader.load("b")
        expectEquals(4, net.calls.get(), "b was evicted")
    }
    imageTest("A recycled view never shows the old image") { loader, net ->
        val gate = CompletableDeferred<Unit>(); net.gates["old"] = gate
        val shown = java.util.concurrent.CopyOnWriteArrayList<String>()
        val view = object : ImageTarget {
            override var request: Job? = null
            override fun show(image: Image) { shown += image.url }
        }
        loader.bind(view, "old"); delay(50)
        loader.bind(view, "new"); delay(50)
        gate.complete(Unit); delay(100)
        expectEquals(listOf("new"), shown.toList())
    }
}
`
};
