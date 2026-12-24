package dev.tally

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlin.time.Clock
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.todayIn
import okio.Path.Companion.toPath

/** Manual dependency injection. For an app this size, one small class is enough. */
class AppContainer(dataStorePath: String) {
    // Create one DataStore per file, once per process. Two instances on the same file crash.
    private val store: DataStore<Preferences> =
        PreferenceDataStoreFactory.createWithPath(
            // A damaged file is replaced by an empty one. Otherwise the app would crash at every start.
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        ) { dataStorePath.toPath() }

    val today = Today { Clock.System.todayIn(TimeZoneContext.System.currentTimeZone()).toEpochDays() }
    val habits: HabitRepository = DataStoreHabitRepository(store)
}
