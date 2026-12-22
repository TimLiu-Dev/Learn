package mocks.m01

/**
 * M01 Android Starter (Mid L4) — 3 planted bugs to fix in Android Studio / IntelliJ:
 * 1. MutableList inside MutableStateFlow skips Jetpack Compose recomposition.
 * 2. GlobalScope leaks coroutine past ViewModel.onCleared().
 * 3. addAll() duplicates posts on pull-to-refresh instead of merging by stable id.
 *
 * Task: Refactor to immutable FeedUiState + viewModelScope + deduplicated newest-first merge.
 */
data class Post(val id: String, val createdAtMs: Long, val liked: Boolean)

data class FeedUiState(
    val items: List<Post> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

fun mergeFeedPagesReference(existing: List<Post>, incoming: List<Post>): List<Post> {
    val byId = LinkedHashMap<String, Post>()
    existing.forEach { byId[it.id] = it }
    incoming.forEach { byId[it.id] = it }
    return byId.values.sortedWith(compareByDescending<Post> { it.createdAtMs }.thenByDescending { it.id })
}
