package mobile

import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*

class WatchdogTest {
    private val main = Executors.newSingleThreadExecutor()
    private val stalls = AtomicInteger()
    private val watchdog = Watchdog(main, limitMs = 200) { stalls.incrementAndGet() }

    @AfterTest fun stop() { watchdog.close(); main.shutdownNow() }

    @Test fun `short work is fine`() {
        repeat(10) { main.execute { Thread.sleep(20) } }
        Thread.sleep(400)
        assertEquals(0, stalls.get())
    }

    @Test fun `each stall is reported once`() {
        main.submit { Thread.sleep(900) }.get()
        Thread.sleep(150)
        assertEquals(1, stalls.get())
        main.submit { Thread.sleep(700) }.get()
        Thread.sleep(150)
        assertEquals(2, stalls.get())
    }

    @Test fun `stops after close`() {
        watchdog.close()
        Thread.sleep(50)
        main.submit { Thread.sleep(500) }.get()
        Thread.sleep(50)
        assertEquals(0, stalls.get())
        // Guard against passing by doing nothing at all:
        Watchdog(main, 100) { stalls.incrementAndGet() }.use { main.submit { Thread.sleep(400) }.get() }
        assertEquals(1, stalls.get())
    }
}
