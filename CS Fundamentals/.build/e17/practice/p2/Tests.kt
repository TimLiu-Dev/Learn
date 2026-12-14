import org.junit.Assert.assertEquals
import org.junit.Test

class RollingTest {
    private fun v1(id: Int, ready: Boolean = true) = Rep(id, "v1", ready)
    private fun v2(id: Int, ready: Boolean = true) = Rep(id, "v2", ready)

    @Test fun `too few replicas means start one`() {
        assertEquals("start", nextAction(3, "v1", listOf(v1(1))))
    }

    @Test fun `too many replicas stops a not-ready one first`() {
        assertEquals("stop r2", nextAction(1, "v1", listOf(v1(1), v1(2, ready = false))))
    }

    @Test fun `an update starts with one extra new replica`() {
        assertEquals("start", nextAction(2, "v2", listOf(v1(1), v1(2))))
    }

    @Test fun `while the new replica warms up, nothing old is stopped`() {
        assertEquals("wait", nextAction(2, "v2", listOf(v1(1), v1(2), v2(3, ready = false))))
    }

    @Test fun `once it is ready, one old replica goes`() {
        assertEquals("stop r1", nextAction(2, "v2", listOf(v1(1), v1(2), v2(3))))
    }

    @Test fun `when enough new ones are ready, the rest of the old ones go`() {
        assertEquals("stop r2", nextAction(2, "v2", listOf(v1(2), v2(3), v2(4))))
    }

    @Test fun `a version that never becomes ready never removes the old ones`() {
        assertEquals("wait", nextAction(2, "bad", listOf(v2(3), v2(4), Rep(5, "bad", ready = false))))
    }

    @Test fun `nothing to do in the steady state`() {
        assertEquals("wait", nextAction(2, "v2", listOf(v2(3), v2(4))))
    }
}
