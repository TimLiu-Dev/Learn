package drills

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class Lesson38Test {
    @Test fun delivers_values_until_cancelled() = runTest {
        val source = MutableStateFlow(1)
        val seen = mutableListOf<Int>(); val errors = mutableListOf<String>()
        val subscription = FlowBridge(source, backgroundScope).subscribe({ seen += it }, { errors += it })
        runCurrent(); source.value = 2; runCurrent()
        subscription.cancel(); subscription.cancel()
        source.value = 3; runCurrent()
        assertEquals(listOf(1, 2), seen)
        assertEquals(emptyList(), errors, "Cancelling is not an error")
    }

    @Test fun reports_a_failure_once_instead_of_throwing() = runTest {
        val errors = mutableListOf<String>(); val seen = mutableListOf<Int>()
        FlowBridge(flow<Int> { emit(1); error("socket closed") }, this).subscribe({ seen += it }, { errors += it })
        advanceUntilIdle()
        assertEquals(listOf(1), seen)
        assertEquals(listOf("socket closed"), errors)
    }

    @Test fun one_failed_subscription_leaves_others_alive() = runTest {
        val good = MutableStateFlow(1); val seen = mutableListOf<Int>()
        val scope = CoroutineScope(coroutineContext + Job())
        FlowBridge(flow<Int> { error("x") }, scope).subscribe({}, {})
        FlowBridge(good, scope).subscribe({ seen += it }, {})
        runCurrent(); good.value = 2; runCurrent()
        assertEquals(listOf(1, 2), seen)
        scope.cancel()
    }
}
