package payvault

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.*

class Ex1MoneyTest {
    @Test fun `adds the same currency`() = assertEquals(Money(300, "USD"), Money(100, "USD") + Money(200, "USD"))
    @Test fun `refuses mixed currencies`() { assertFailsWith<IllegalArgumentException> { Money(1, "USD") + Money(1, "EUR") } }
    @Test fun `refuses negative amounts`() { assertFailsWith<IllegalArgumentException> { Money(-1, "USD") } }
}

class Ex2AdapterTest {
    private class FakeSdk : CardSdk {
        lateinit var callback: CardSdk.Callback
        var cancelled = false
        override fun pay(cents: Long, callback: CardSdk.Callback): CardSdk.Call {
            this.callback = callback
            return object : CardSdk.Call { override fun cancel() { cancelled = true } }
        }
    }
    private val sdk = FakeSdk()

    @Test fun `returns the receipt`() = runTest {
        val result = async(start = CoroutineStart.UNDISPATCHED) { CardSdkAdapter(sdk).charge("k", 5) }
        sdk.callback.onSuccess("r1")
        assertEquals(Receipt("r1"), result.await())
    }
    @Test fun `throws the SDK error`() = runTest {
        val result = async(start = CoroutineStart.UNDISPATCHED) { runCatching { CardSdkAdapter(sdk).charge("k", 5) } }
        sdk.callback.onError(IOException("down"))
        assertIs<IOException>(result.await().exceptionOrNull())
    }
    @Test fun `cancels the SDK call`() = runTest {
        launch(start = CoroutineStart.UNDISPATCHED) { CardSdkAdapter(sdk).charge("k", 5) }.cancelAndJoin()
        assertTrue(sdk.cancelled)
    }
}

class Ex3DecoratorsTest {
    @Test fun `retries network errors with the same key and backoff`() = runTest {
        val keys = mutableListOf<String>()
        val flaky = PaymentGateway { key, _ -> keys += key; if (keys.size < 3) throw IOException() else Receipt("ok") }
        assertEquals(Receipt("ok"), Retrying(flaky, 3) { 100L * (it + 1) }.charge("k1", 5))
        assertEquals(listOf("k1", "k1", "k1"), keys)
        assertEquals(300, currentTime) // 100 + 200 of virtual time
    }
    @Test fun `gives up after the last attempt`() = runTest {
        var calls = 0
        assertFailsWith<IOException> { Retrying({ _, _ -> calls++; throw IOException() }, 2) { 1 }.charge("k", 5) }
        assertEquals(2, calls)
    }
    @Test fun `does not retry a rejected payment`() = runTest {
        var calls = 0
        assertFailsWith<IllegalStateException> { Retrying({ _, _ -> calls++; error("declined") }, 3) { 1 }.charge("k", 5) }
        assertEquals(1, calls)
    }
    @Test fun `metrics see each attempt when they are inside the retry`() = runTest {
        val log = mutableListOf<String>(); var calls = 0
        val gateway = PaymentGateway { _, _ -> if (calls++ == 0) throw IOException() else Receipt("ok") }
        Retrying(Metered(gateway, log::add), 3) { 1 }.charge("k", 5)
        assertEquals(listOf("error", "ok"), log)
    }
}

class Ex4StrategyTest {
    private val quoter = Quoter(mapOf("ach" to FeePolicy { 25 }, "card" to FeePolicy { it.cents / 100 }))
    @Test fun `applies the policy of the rail`() = assertEquals(Quote(100, 10_100), quoter.quote(Order("card", 10_000)))
    @Test fun `VIP pays no fee`() = assertEquals(Quote(0, 500), quoter.quote(Order("ach", 500, vip = true)))
    @Test fun `unknown rail`() { assertFailsWith<IllegalArgumentException> { quoter.quote(Order("cash", 1)) } }
}

class Ex5StateTest {
    @Test fun `path with 3DS`() {
        val events = listOf(TxEvent.Submit, TxEvent.Require3DS("u"), TxEvent.Approve("t1"))
        assertEquals(TxState.Settled("t1"), events.fold(TxState.Draft as TxState, ::reduce))
    }
    @Test fun `decline`() = assertEquals(TxState.Failed("limit"), reduce(TxState.Authorizing, TxEvent.Decline("limit")))
    @Test fun `illegal moves throw`() {
        val illegal = listOf(
            TxState.Draft to TxEvent.Approve("t"), TxState.Authorizing to TxEvent.Submit,
            TxState.Challenge3DS("u") to TxEvent.Require3DS("u"),
            TxState.Settled("t") to TxEvent.Decline("x"), TxState.Failed("x") to TxEvent.Submit,
        )
        illegal.forEach { (state, event) -> assertFailsWith<IllegalStateException>("$state + $event") { reduce(state, event) } }
    }
}

class Ex6ChainTest {
    private var expensive = 0
    private val pipeline = CompliancePipeline(listOf(
        TransferCheck { if (it > 100) Verdict.Reject("limit") else Verdict.Pass },
        TransferCheck { expensive++; if (it % 2 == 1L) Verdict.Reject("odd") else Verdict.Pass },
    ))
    @Test fun `stops at the first rejection`() = runTest {
        assertEquals(Verdict.Reject("limit"), pipeline.firstProblem(101)); assertEquals(0, expensive)
    }
    @Test fun `passes`() = runTest { assertEquals(Verdict.Pass, pipeline.firstProblem(2)) }
    @Test fun `collects all`() = runTest { assertEquals(listOf("limit", "odd"), pipeline.allProblems(101)) }
}

class Ex7RepositoryTest {
    private class FakeDao : WalletDao {
        val row = MutableStateFlow<Long?>(10)
        override fun observe() = row
        override suspend fun save(cents: Long) { row.value = cents }
    }
    private val dao = FakeDao()
    @Test fun `a sync reaches the UI through the database`() = runTest {
        val repo = WalletRepository(dao) { 99 }
        assertTrue(repo.sync()); assertEquals(99, repo.balance().first())
    }
    @Test fun `offline keeps the old row`() = runTest {
        val repo = WalletRepository(dao) { throw IOException() }
        assertFalse(repo.sync()); assertEquals(10, repo.balance().first())
    }
    @Test fun `cancellation is not an error to swallow`() = runTest {
        assertFailsWith<CancellationException> { WalletRepository(dao) { throw CancellationException() }.sync() }
    }
}

class Ex8OutboxTest {
    private class FakeStore(vararg rows: OutboxRow) : OutboxStore {
        val rows = rows.toMutableList()
        override suspend fun pending() = rows.filter { it.state == RowState.PENDING }
        override suspend fun mark(key: String, state: RowState) { rows.replaceAll { if (it.idempotencyKey == key) it.copy(state = state) else it } }
    }
    private val store = FakeStore(OutboxRow("a", 1), OutboxRow("b", 2), OutboxRow("c", 3))
    private fun states() = store.rows.map { it.state }

    @Test fun `a permanent rejection does not block the queue`() = runTest {
        assertEquals(FlushResult.DONE, flush(store) { key, _ -> if (key == "a") 422 else 201 })
        assertEquals(listOf(RowState.REJECTED, RowState.SENT, RowState.SENT), states())
    }
    @Test fun `a server error stops and keeps the row`() = runTest {
        assertEquals(FlushResult.RETRY_LATER, flush(store) { key, _ -> if (key == "b") 503 else 200 })
        assertEquals(listOf(RowState.SENT, RowState.PENDING, RowState.PENDING), states())
    }
    @Test fun `a lost reply is retried with the same key and charged once`() = runTest {
        val charged = mutableMapOf<String, Long>(); var dropReply = true
        val server = TransferApi { key, cents ->
            charged.putIfAbsent(key, cents)
            if (dropReply) { dropReply = false; throw IOException("reply lost") }
            200
        }
        assertEquals(FlushResult.RETRY_LATER, flush(store, server))
        assertEquals(FlushResult.DONE, flush(store, server))
        assertEquals(6, charged.values.sum())
    }
}

class Ex9BreakerTest {
    private var now = 0L
    private val breaker = Breaker(limit = 2, cooldownMs = 100) { now }
    private suspend fun trip() = repeat(2) { runCatching { breaker.call<Unit> { throw IOException() } } }

    @Test fun `opens after the limit`() = runTest {
        trip(); var called = false
        assertFailsWith<CircuitOpenException> { breaker.call { called = true } }
        assertFalse(called)
    }
    @Test fun `one probe at a time, and success closes it`() = runTest {
        trip(); now = 100
        val gate = CompletableDeferred<Unit>()
        val probe = async(start = CoroutineStart.UNDISPATCHED) { breaker.call { gate.await(); 7 } }
        assertFailsWith<CircuitOpenException> { breaker.call { 1 } }
        gate.complete(Unit)
        assertEquals(7, probe.await()); assertEquals(2, breaker.call { 2 })
    }
    @Test fun `a cancelled probe does not block the next one`() = runTest {
        trip(); now = 100
        launch(start = CoroutineStart.UNDISPATCHED) { breaker.call { awaitCancellation() } }.cancelAndJoin()
        assertEquals(3, breaker.call { 3 })
    }
}
