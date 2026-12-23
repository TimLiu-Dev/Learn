package dev.pulse.rollout

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class M3MigrationTest {
    private val events = mutableListOf<MigrationEvent>()
    private val old = listOf("a" to 1, "b" to 2, "c" to 3)
    private var sharedCalls = 0

    private fun TestScope.loader(shared: suspend () -> List<Pair<String, Int>>) =
        MigratingLoader({ old }, { sharedCalls++; shared() }, { it.first }, backgroundScope) { events += it }

    private fun modes(config: RolloutConfig) = (1..2_000).groupingBy { config.modeFor("incidents", "user$it") }.eachCount()

    @Test fun percentages_are_respected() {
        val counts = modes(RolloutConfig(shadowPercent = 30, sharedPercent = 10))
        assertTrue(counts[Mode.SHARED] in 140..260, "$counts"); assertTrue(counts[Mode.SHADOW] in 500..700, "$counts")
        assertEquals(mapOf(Mode.SHARED to 2_000), modes(RolloutConfig(0, 100)))
    }

    @Test fun raising_the_percentage_never_moves_a_user_back() {
        val small = RolloutConfig(20, 10); val large = RolloutConfig(20, 50)
        val early = (1..500).map { "user$it" }.filter { small.modeFor("incidents", it) == Mode.SHARED }
        assertTrue(early.isNotEmpty()); assertTrue(early.all { large.modeFor("incidents", it) == Mode.SHARED })
    }

    @Test fun kill_switch_wins() = assertEquals(
        listOf(Mode.SHARED, Mode.LEGACY),
        listOf(false, true).map { RolloutConfig(0, 100, killSwitch = it).modeFor("incidents", "u") },
    )

    @Test fun legacy_never_touches_the_new_code() = runTest {
        assertEquals(old, loader { error("must not run") }.load(Mode.LEGACY)); assertEquals(0, sharedCalls)
    }

    @Test fun shadow_does_not_make_the_user_wait() = runTest {
        assertEquals(old, loader { delay(5_000); emptyList() }.load(Mode.SHADOW))
        assertEquals(0, currentTime); advanceTimeBy(5_001)
        assertEquals<List<MigrationEvent>>(listOf(MigrationEvent.Mismatch(setOf("a", "b", "c"), emptySet(), emptySet())), events)
    }

    @Test fun shadow_reports_differences_not_order() = runTest {
        loader { old.reversed() }.load(Mode.SHADOW); runCurrent()
        assertEquals(1, sharedCalls); assertEquals(emptyList(), events)
        loader { listOf("a" to 1, "b" to 9, "d" to 4) }.load(Mode.SHADOW); runCurrent()
        assertEquals<List<MigrationEvent>>(listOf(MigrationEvent.Mismatch(setOf("c"), setOf("d"), setOf("b"))), events)
    }

    @Test fun new_code_crashing_is_invisible_but_reported() = runTest {
        for (mode in listOf(Mode.SHADOW, Mode.SHARED)) {
            events.clear()
            assertEquals(old, loader { throw IllegalStateException("bug") }.load(mode)); runCurrent()
            assertEquals<List<MigrationEvent>>(listOf(MigrationEvent.SharedFailed("IllegalStateException")), events)
        }
    }

    @Test fun shared_returns_the_new_answer() = runTest {
        assertEquals(listOf("z" to 0), loader { listOf("z" to 0) }.load(Mode.SHARED))
    }

    @Test fun cancellation_is_not_a_failure() = runTest {
        assertFailsWith<CancellationException> { loader { throw CancellationException("left") }.load(Mode.SHARED) }
        assertEquals(emptyList(), events)
    }
}
