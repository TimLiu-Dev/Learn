package drills

/**
 * Load both parts of the dashboard AT THE SAME TIME.
 *  - If the profile fails, the whole load fails: let the exception out.
 *  - If only the alerts fail, return an empty list and alertsFailed = true.
 *  - If the caller is cancelled, everything stops. Never swallow CancellationException.
 */
suspend fun loadDashboard(
    fetchProfile: suspend () -> String,
    fetchAlerts: suspend () -> List<String>,
): Dashboard {
    // This starter runs one after the other and has no failure handling.
    val profile = fetchProfile()
    val alerts = fetchAlerts()
    return Dashboard(profile, alerts, alertsFailed = false)
}
