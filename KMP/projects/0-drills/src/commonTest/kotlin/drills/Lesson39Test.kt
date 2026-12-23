package drills

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class Lesson39Test {
    private val reports = mutableListOf<Mismatch>()
    private val runner = ShadowRunner({ true }, { reports += it })

    @Test fun matching_results_are_quiet() = runTest {
        assertEquals(10, runner.run("total", { 10 }, { 10 }))
        assertTrue(reports.isEmpty())
    }
    @Test fun mismatch_is_reported_but_legacy_wins() = runTest {
        assertEquals(10, runner.run("total", { 10 }, { 11 }))
        assertEquals(listOf(Mismatch("total", "10", "11")), reports)
    }
    @Test fun a_crash_in_shared_code_is_contained() = runTest {
        assertEquals(10, runner.run("total", { 10 }, { error("boom") }))
        assertEquals(listOf(Mismatch("total", "10", "threw boom")), reports)
    }
    @Test fun unsampled_calls_never_touch_shared_code() = runTest {
        var touched = false
        assertEquals(10, ShadowRunner({ false }, { reports += it }).run("total", { 10 }, { touched = true; 11 }))
        assertFalse(touched); assertTrue(reports.isEmpty())
    }
    @Test fun legacy_failure_behaves_as_before() = runTest {
        var touched = false
        assertFailsWith<IllegalStateException> { runner.run("total", { error("legacy") }, { touched = true; 1 }) }
        assertFalse(touched); assertTrue(reports.isEmpty())
    }
    @Test fun cancellation_passes_through() = runTest {
        assertFailsWith<CancellationException> { runner.run("t", { 1 }, { throw CancellationException("x") }) }
        assertTrue(reports.isEmpty())
    }
}
