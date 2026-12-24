package ex07

import app.cash.turbine.test
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Ex07SearchViewModelTest {

    private val searched = mutableListOf<String>()

    /** A search that takes 100 ms of virtual time. */
    private fun TestScope.viewModel() = SearchViewModel(backgroundScope) { text ->
        searched += text
        delay(100)
        listOf("$text result")
    }

    @Test
    fun `shows loading and then the results`() = runTest {
        val viewModel = viewModel()

        viewModel.state.test {
            assertThat(awaitItem()).isEqualTo(SearchState.Idle)
            viewModel.onQueryChange("tea")
            assertThat(awaitItem()).isEqualTo(SearchState.Loading)
            assertThat(awaitItem()).isEqualTo(SearchState.Results(listOf("tea result")))
        }
    }

    @Test
    fun `waits 300 ms after the last key press`() = runTest {
        val viewModel = viewModel()
        runCurrent()

        viewModel.onQueryChange("t")
        advanceTimeBy(299)
        viewModel.onQueryChange("tea")
        advanceTimeBy(300) // runs everything before 300 ms, not the task at exactly 300 ms
        assertThat(searched).isEmpty()

        runCurrent()
        assertThat(searched).containsExactly("tea")
    }

    @Test
    fun `a newer query cancels the search that is running`() = runTest {
        val finished = mutableListOf<String>()
        val viewModel = SearchViewModel(backgroundScope) { text ->
            delay(1000)
            finished += text
            listOf(text)
        }
        viewModel.onQueryChange("tea")
        advanceTimeBy(500) // the search for "tea" has started and is not finished

        viewModel.onQueryChange("cup")
        advanceTimeBy(2000)

        assertThat(finished).containsExactly("cup")
        assertThat(viewModel.state.value).isEqualTo(SearchState.Results(listOf("cup")))
    }

    @Test
    fun `clearing the text goes back to idle without searching`() = runTest {
        val viewModel = viewModel()
        viewModel.onQueryChange("tea")
        advanceTimeBy(1000)

        viewModel.onQueryChange("  ")
        advanceTimeBy(1000)

        assertThat(viewModel.state.value).isEqualTo(SearchState.Idle)
        assertThat(searched).containsExactly("tea")
    }

    @Test
    fun `shows failed when there is no network, and the next search works`() = runTest {
        var online = false
        val viewModel = SearchViewModel(backgroundScope) { text ->
            if (!online) throw IOException("no network")
            listOf(text)
        }
        viewModel.onQueryChange("tea")
        advanceTimeBy(1000)
        assertThat(viewModel.state.value).isEqualTo(SearchState.Failed)

        online = true
        viewModel.onQueryChange("cup")
        advanceTimeBy(1000)
        assertThat(viewModel.state.value).isEqualTo(SearchState.Results(listOf("cup")))
    }
}
