package drills

import kotlinx.coroutines.flow.Flow

sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Results(val items: List<String>) : SearchState
    data object Failed : SearchState
}

/**
 * Search as the user types.
 *  - Blank text gives Idle straight away and never calls search().
 *  - Otherwise wait for a 300 ms pause, emit Loading, then Results or Failed.
 *  - New text cancels the search in progress. A failure must not end the flow.
 *  - Trim the text, and ignore new text that is the same as the text just before it.
 */
fun searchStates(queries: Flow<String>, search: suspend (String) -> List<String>): Flow<SearchState> =
    TODO("Lesson 26")
