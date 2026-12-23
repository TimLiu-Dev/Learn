package foundations

data class Dashboard(val profile: String, val posts: Int)

/** Both requests overlap. If one fails, the other is cancelled. */
suspend fun loadDashboard(
    fetchProfile: suspend () -> String,
    fetchPosts: suspend () -> Int,
): Dashboard = Dashboard(fetchProfile(), fetchPosts()) // TODO: one after the other
