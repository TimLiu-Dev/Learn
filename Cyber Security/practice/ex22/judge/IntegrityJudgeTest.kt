package ex22

import ex22.Action.INVITE
import ex22.Action.PAY
import ex22.Action.READ
import ex22.Decision.ALLOW
import ex22.Decision.REFUSE
import ex22.Decision.STEP_UP
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class IntegrityJudgeTest {
    private val now = 1_798_113_600_000
    private val values = listOf("ana", "ben", "1250")
    private fun good(action: Action = PAY) = Verdict("com.splitsafe.app", IntegrityPolicy.requestHash(action, values), now - 5_000, "PLAY_RECOGNIZED", listOf("MEETS_DEVICE_INTEGRITY"))
    private fun decide(verdict: Verdict?, action: Action = PAY, v: List<String> = values) = IntegrityPolicy.decide(action, v, verdict, now)

    @Test fun `honest users can do everything`() = Action.entries.forEach { assertEquals(ALLOW, decide(good(it), it), "$it") }

    @Test fun `the hash is stable, long, and the same on both sides`() {
        assertEquals(IntegrityPolicy.requestHash(PAY, values), IntegrityPolicy.requestHash(PAY, values.toList()))
        assertTrue(IntegrityPolicy.requestHash(PAY, values).length >= 43, "A short hash can be guessed. Use SHA-256")
    }

    @Test fun `different requests have different hashes`() {
        val hash = IntegrityPolicy::requestHash
        assertNotEquals(hash(PAY, listOf("ben1", "250")), hash(PAY, listOf("ben", "1250")), "The amount moved into the name")
        assertNotEquals(hash(PAY, listOf("a,b", "c")), hash(PAY, listOf("a", "b,c")), "A comma in a value")
        assertNotEquals(hash(PAY, listOf("a|b", "c")), hash(PAY, listOf("a", "b|c")), "A line in a value")
        assertNotEquals(hash(PAY, listOf("a", "")), hash(PAY, listOf("a")), "An empty value")
        assertNotEquals(hash(PAY, values), hash(READ, values), "Another action")
        // Aa and BB have the same hashCode in Java
        assertNotEquals(hash(PAY, listOf("Aa")), hash(PAY, listOf("BB")), "Two texts with the same hashCode")
    }

    @Test fun `a verdict for another payment is refused`() {
        assertEquals(REFUSE, decide(good(), v = listOf("ana", "ben", "99999")))
        assertEquals(REFUSE, decide(good(READ), PAY))
    }

    @Test fun `old, future and foreign verdicts are refused, also for reading`() = Action.entries.forEach {
        assertEquals(REFUSE, decide(good(it).copy(timestampMillis = now - 600_000), it), "old, $it")
        assertEquals(REFUSE, decide(good(it).copy(timestampMillis = now + 600_000), it), "future, $it")
        assertEquals(REFUSE, decide(good(it).copy(timestampMillis = null), it), "no time, $it")
        assertEquals(REFUSE, decide(good(it).copy(packageName = "com.other.app"), it), "foreign, $it")
    }

    @Test fun `an outage only makes payments harder`() {
        assertEquals(ALLOW, decide(null, READ)); assertEquals(ALLOW, decide(null, INVITE)); assertEquals(STEP_UP, decide(null, PAY))
    }

    @Test fun `weak signals lead to one more step`() {
        assertEquals(STEP_UP, decide(good().copy(device = emptyList())))
        assertEquals(STEP_UP, decide(good().copy(device = listOf("MEETS_BASIC_INTEGRITY"))))
        assertEquals(STEP_UP, decide(good().copy(app = "UNEVALUATED")))
        assertEquals(STEP_UP, decide(good(INVITE).copy(app = "UNRECOGNIZED_VERSION"), INVITE))
        assertEquals(ALLOW, decide(good(INVITE).copy(app = "UNEVALUATED"), INVITE))
        assertEquals(ALLOW, decide(good(READ).copy(app = "UNRECOGNIZED_VERSION", device = emptyList()), READ))
    }
}
