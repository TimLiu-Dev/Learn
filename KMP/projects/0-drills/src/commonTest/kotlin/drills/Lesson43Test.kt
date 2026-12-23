package drills

import kotlin.math.abs
import kotlin.test.*

class Lesson43Test {
    private val users = (1..10_000).map { "user-$it" }
    private fun enabled(flag: String, percent: Int) = users.filter { isInRollout(flag, it, percent) }.toSet()

    @Test fun edges() { assertEquals(0, enabled("sync", 0).size); assertEquals(users.size, enabled("sync", 100).size) }
    @Test fun roughly_the_right_share() = assertTrue(abs(enabled("sync", 25).size - 2_500) < 250)
    @Test fun growing_the_rollout_never_removes_anyone() {
        val five = enabled("sync", 5); val fifty = enabled("sync", 50)
        assertTrue(five.isNotEmpty() && fifty.containsAll(five))
    }
    @Test fun flags_are_independent() {
        val both = (enabled("sync", 50) intersect enabled("search", 50)).size
        assertTrue(abs(both - 2_500) < 300, "Expected about a quarter in both, got $both")
    }
    @Test fun matches_the_agreed_algorithm() {
        // Worked out separately, so Android, iOS and the backend can all check against them.
        assertEquals(EXPECTED_BUCKETS, EXPECTED_BUCKETS.mapValues { (key, _) ->
            val (flag, user) = key.split(":")
            (0..99).first { isInRollout(flag, user, it + 1) }
        })
    }
    private companion object { val EXPECTED_BUCKETS = mapOf("sync:user-1" to 89, "sync:josé" to 24, "new-editor:42" to 75) }
}
