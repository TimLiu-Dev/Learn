package ex07

import app.cash.turbine.test
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/** Exercise 7. The code under test: production/src/main/kotlin/ex07/SearchViewModel.kt */
class Ex07SearchViewModelTest {

    private val searched = mutableListOf<String>()

    /** The search takes 100 ms of virtual time. backgroundScope is cancelled when the test ends. */
    private fun TestScope.viewModel() = SearchViewModel(backgroundScope) { text ->
        searched += text
        delay(100)
        listOf("$text result")
    }

    // Worked example with Turbine: awaitItem() waits for the next state, in virtual time.
    @Test
    fun `shows loading after typing`() = runTest {
        val viewModel = viewModel()

        viewModel.state.test {
            assertThat(awaitItem()).isEqualTo(SearchState.Idle)
            viewModel.onQueryChange("tea")
            assertThat(awaitItem()).isEqualTo(SearchState.Loading)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // TODO
    //  - loading is followed by the results
    //  - nothing is searched before 300 ms, and a key press in between starts the 300 ms again.
    //    advanceTimeBy(300) runs what is due BEFORE 300 ms. runCurrent() then runs what is due at 300 ms.
    //  - a newer query cancels a search that is still running (give this test its own slow search)
    //  - a blank text goes back to Idle and does not search
    //  - an IOException shows Failed, and the next search works again
    //  Outside Turbine you can read viewModel.state.value after advancing the time.
    //  advanceTimeBy and runCurrent need @OptIn(ExperimentalCoroutinesApi::class) on the class.
}
