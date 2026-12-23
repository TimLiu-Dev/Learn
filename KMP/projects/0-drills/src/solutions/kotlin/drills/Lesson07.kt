package drills

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

suspend fun loadDashboard(
    fetchProfile: suspend () -> String,
    fetchAlerts: suspend () -> List<String>,
): Dashboard = coroutineScope {
    val profile = async { fetchProfile() }
    // The try/catch lives INSIDE async. Around await() it would be too late:
    // a failed child has already cancelled this scope.
    val alerts = async {
        try {
            fetchAlerts()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }
    val loaded = alerts.await()
    Dashboard(profile.await(), loaded.orEmpty(), alertsFailed = loaded == null)
}
