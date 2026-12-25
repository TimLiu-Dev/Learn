package ondevice

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RetryTest {
    @Test fun `waits longer each time`() = runTest {
        var calls = 0
        val answer = retryWhenBusy(maxRetries = 3, firstDelayMs = 500) {
            if (++calls < 4) throw BusyException()
            "ok"
        }
        assertEquals("ok", answer)
        assertEquals(500L + 1_000 + 2_000, currentTime)
    }

    @Test fun `gives up after the last retry`() = runTest {
        var calls = 0
        assertFailsWith<BusyException> {
            retryWhenBusy<Unit>(maxRetries = 2, firstDelayMs = 10) { calls++; throw BusyException() }
        }
        assertEquals(3, calls)
    }

    @Test fun `never retries a cancelled call`() = runTest {
        var calls = 0
        assertFailsWith<CancellationException> {
            retryWhenBusy<Unit>(maxRetries = 5, firstDelayMs = 10) { calls++; throw CancellationException() }
        }
        assertEquals(1, calls)
    }
}
