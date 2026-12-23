package mobile

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.*
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class AdaptersTest {
    private class FakeCall : LegacyCall {
        lateinit var ok: (String) -> Unit
        lateinit var fail: (Exception) -> Unit
        var cancelled = 0
        override fun enqueue(onResult: (String) -> Unit, onError: (Exception) -> Unit) { ok = onResult; fail = onError }
        override fun cancel() { cancelled++ }
    }

    private class FakeSensor : Sensor {
        val listeners = mutableListOf<(Int) -> Unit>()
        override fun register(listener: (Int) -> Unit) { listeners += listener }
        override fun unregister(listener: (Int) -> Unit) { listeners -= listener }
    }

    @Test fun `delivers the result`() = runTest(timeout = 5.seconds) {
        val call = FakeCall()
        launch { assertEquals("hi", call.await()) }
        runCurrent()
        call.ok("hi")
    }

    @Test fun `delivers the error`() = runTest(timeout = 5.seconds) {
        val call = FakeCall()
        launch { assertFailsWith<IOException> { call.await() } }
        runCurrent()
        call.fail(IOException("offline"))
    }

    @Test fun `cancelling cancels the call`() = runTest(timeout = 5.seconds) {
        val call = FakeCall()
        val job = launch { call.await() }
        runCurrent()
        job.cancel()
        runCurrent()
        assertEquals(1, call.cancelled)
        assertTrue(job.isCompleted)
    }

    @Test fun `listens only while collected`() = runTest(timeout = 5.seconds) {
        val sensor = FakeSensor()
        val readings = sensor.readings()
        assertEquals(0, sensor.listeners.size)
        val got = mutableListOf<Int>()
        val job = launch { readings.collect { got += it } }
        runCurrent()
        assertEquals(1, sensor.listeners.size)
        sensor.listeners.single()(7)
        runCurrent()
        job.cancel()
        runCurrent()
        assertEquals(listOf(7), got)
        assertEquals(0, sensor.listeners.size)
    }
}
