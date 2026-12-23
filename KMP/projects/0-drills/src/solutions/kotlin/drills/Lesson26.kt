package drills

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest

sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Results(val items: List<String>) : SearchState
    data object Failed : SearchState
}

@OptIn(ExperimentalCoroutinesApi::class)
fun searchStates(queries: Flow<String>, search: suspend (String) -> List<String>): Flow<SearchState> =
    queries.map { it.trim() }.distinctUntilChanged().transformLatest { query ->
        if (query.isEmpty()) {
            emit(SearchState.Idle)
            return@transformLatest
        }
        delay(300) // cancelled by newer text, so this acts as the debounce
        emit(SearchState.Loading)
        val outcome = try {
            SearchState.Results(search(query))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SearchState.Failed
        }
        emit(outcome)
    }
