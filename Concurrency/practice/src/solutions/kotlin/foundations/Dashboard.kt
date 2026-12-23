package foundations

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

data class Dashboard(val profile: String, val posts: Int)

/** Both requests overlap. If one fails, the other is cancelled. */
suspend fun loadDashboard(
    fetchProfile: suspend () -> String,
    fetchPosts: suspend () -> Int,
): Dashboard = coroutineScope {
    val profile = async { fetchProfile() }
    val posts = async { fetchPosts() }
    Dashboard(profile.await(), posts.await())
}
