package ondevice

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FakeModel : AutoCloseable {
    var closed = false
    override fun close() { closed = true }
}

class ModelHolderTest {
    @Test fun `ten callers share one model`() = runTest {
        var loads = 0
        val holder = ModelHolder { delay(1_000); loads++; FakeModel() }
        List(10) { async { holder.use { } } }.awaitAll()
        assertEquals(1, loads)
    }

    @Test fun `release waits for the running call`() = runTest {
        val model = FakeModel()
        val holder = ModelHolder { model }
        val job = launch { holder.use { delay(100); assertFalse(it.closed, "closed during a run") } }
        runCurrent()
        holder.release()
        assertTrue(job.isCompleted)
        assertTrue(model.closed)
    }

    @Test fun `loads again after release`() = runTest {
        var loads = 0
        val holder = ModelHolder { loads++; FakeModel() }
        holder.use { }
        holder.release()
        holder.use { assertFalse(it.closed) }
        assertEquals(2, loads)
    }
}
