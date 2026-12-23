package dev.tally

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * MILESTONE 2 - persistence (lesson 13)
 *
 * Store the list of habits as one JSON string in the preferences DataStore.
 *  - Do every change inside store.edit { }, so read-modify-write is atomic.
 *  - add(): trim the name, ignore blank names, use Uuid.random() for the id.
 *  - If the stored text cannot be parsed, start from an empty list instead of crashing.
 *
 * Run: ./gradlew :shared:jvmTest --tests "*M2*"
 */
class DataStoreHabitRepository(private val store: DataStore<Preferences>) : HabitRepository {
    override val habits: Flow<List<Habit>> = flowOf(emptyList())
    override suspend fun add(name: String) {}
    override suspend fun toggle(id: String, day: Long) {}
    override suspend fun delete(id: String) {}
}
