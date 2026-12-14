import org.junit.Assert.assertEquals
import org.junit.Test

class ProbeTrackerTest {
    private fun run(t: ProbeTracker, results: String) = results.map { t.record(it == '+') }.joinToString("") { if (it) "H" else "." }

    @Test fun `starts unhealthy, and one success is enough by default`() {
        assertEquals(".H", run(ProbeTracker(3, 1), "-+"))
    }

    @Test fun `three failures in a row are needed to turn unhealthy`() {
        assertEquals("HHH.", run(ProbeTracker(3, 1), "+--" + "-"))
    }

    @Test fun `a success in between resets the failure run`() {
        assertEquals("HHHHHH", run(ProbeTracker(3, 1), "+--+--"))
    }

    @Test fun `successThreshold 2 needs two successes in a row to come back`() {
        assertEquals(".....", run(ProbeTracker(1, 2), "+-+-+"))
    }

    @Test fun `a flapping replica stays out with successThreshold 2`() {
        assertEquals(".H..H", run(ProbeTracker(1, 2), "++-++"))
    }

    @Test fun `failureThreshold 1 reacts to the first failure`() {
        assertEquals("H.", run(ProbeTracker(1, 1), "+-"))
    }
}
