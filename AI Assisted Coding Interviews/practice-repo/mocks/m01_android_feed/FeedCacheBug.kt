package mocks.m01

/**
 * M01 Android Companion Starter (Mid L4) — Offline-First Feed Cache & Cursor Pagination
 *
 * Intentionally contains the 3 planted AI-generated defects from Mock M01 (NO SPOILERS):
 *  - Defect A: Mutates the same MutableList instance inside state holder (breaks Compose equality diffing).
 *  - Defect B: Appends pull-to-refresh pages directly without deduplicating by stable Post.id or sorting newest-first.
 *  - Defect C: Drops concurrent loadNextPage guard and overwrites optimistic local likes on stale server refresh.
 *
 * Open in Android Studio / IntelliJ to refactor and run main() checks once Kotlin CLI or Gradle is enabled.
 */
data class Post(
    val id: String,
    val createdAtMs: Long,
    val title: String,
    val liked: Boolean = false
)

data class Cursor(val createdAtMs: Long, val id: String)

data class FeedPage(val items: List<Post>, val nextCursor: Cursor?)

interface FeedApi {
    fun fetchPage(cursor: Cursor?): FeedPage
}

class BuggyFeedStateHolder(private val api: FeedApi) {
    // PLANTED BUG 1: exposing/mutating a shared MutableList reference!
    val backingList: MutableList<Post> = mutableListOf()
    var nextCursor: Cursor? = null
    var isLoading: Boolean = false
    var errorMessage: String? = null

    fun pullToRefresh() {
        val page = api.fetchPage(cursor = null)
        // PLANTED BUG 2: duplicates existing items and leaves stale order!
        backingList.addAll(page.items)
        nextCursor = page.nextCursor
    }

    fun loadNextPage() {
        // PLANTED BUG 3: no in-flight guard and no null-cursor check!
        val page = api.fetchPage(cursor = nextCursor)
        backingList.addAll(page.items)
        nextCursor = page.nextCursor
    }
}
