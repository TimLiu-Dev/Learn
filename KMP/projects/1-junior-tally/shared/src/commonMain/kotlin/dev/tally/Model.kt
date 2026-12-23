package dev.tally

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** Days are whole numbers (days since 1970-01-01), so the domain has no time zones in it. */
@Serializable
data class Habit(val id: String, val name: String, val doneDays: Set<Long> = emptySet())

interface HabitRepository {
    val habits: Flow<List<Habit>>
    suspend fun add(name: String)
    suspend fun toggle(id: String, day: Long)
    suspend fun delete(id: String)
}

/** Injected so tests can choose what "today" is. */
fun interface Today { fun epochDay(): Long }
