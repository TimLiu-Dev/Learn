package ex07

import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Results(val names: List<String>) : SearchState
    data object Failed : SearchState
}

/**
 * Searches 300 ms after the last key press. A newer query cancels the search that is still running.
 * A blank query goes back to Idle without searching.
 *
 * On Android the scope would be viewModelScope. Here it is a parameter, so a test can pass its own.
 */
@OptIn(FlowPreview::class)
class SearchViewModel(scope: CoroutineScope, private val search: suspend (String) -> List<String>) {

    private val query = MutableStateFlow("")
    private val settledQuery = query.debounce(300)
    private val _state = MutableStateFlow<SearchState>(SearchState.Idle)
    val state: StateFlow<SearchState> = _state.asStateFlow()

    init {
        scope.launch { settledQuery.collectLatest { text -> runSearch(text) } }
    }

    fun onQueryChange(text: String) {
        query.value = text
    }

    private suspend fun runSearch(text: String) {
        if (text.isBlank()) {
            _state.value = SearchState.Idle
            return
        }
        _state.value = SearchState.Loading
        _state.value = try {
            SearchState.Results(search(text))
        } catch (e: IOException) {
            SearchState.Failed
        }
    }
}
