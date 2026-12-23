package dev.tally

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class DataStoreHabitRepository(private val store: DataStore<Preferences>) : HabitRepository {
    private val json = Json { ignoreUnknownKeys = true }
    private val key = stringPreferencesKey("habits")

    override val habits: Flow<List<Habit>> = store.data.map { it.read() }.distinctUntilChanged()

    override suspend fun add(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        change { it + Habit(Uuid.random().toString(), clean) }
    }

    override suspend fun toggle(id: String, day: Long) = change { habits ->
        habits.map { habit ->
            when {
                habit.id != id -> habit
                day in habit.doneDays -> habit.copy(doneDays = habit.doneDays - day)
                else -> habit.copy(doneDays = habit.doneDays + day)
            }
        }
    }

    override suspend fun delete(id: String) = change { habits -> habits.filterNot { it.id == id } }

    private suspend fun change(transform: (List<Habit>) -> List<Habit>) {
        store.edit { it[key] = json.encodeToString(transform(it.read())) }
    }

    private fun Preferences.read(): List<Habit> = try {
        this[key]?.let { json.decodeFromString<List<Habit>>(it) }.orEmpty()
    } catch (e: SerializationException) {
        emptyList()
    }
}
