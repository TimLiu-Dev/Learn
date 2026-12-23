package dev.tally

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HabitRow(val id: String, val name: String, val streak: Int, val doneToday: Boolean)
data class HabitsState(val isLoading: Boolean = true, val rows: List<HabitRow> = emptyList())

class HabitsViewModel(private val repository: HabitRepository, private val today: Today) : ViewModel() {
    val state: StateFlow<HabitsState> = repository.habits
        .map { habits -> HabitsState(isLoading = false, rows = habits.map { it.toRow(today.epochDay()) }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HabitsState())

    fun onAdd(name: String) { viewModelScope.launch { repository.add(name) } }
    fun onToggle(id: String) { viewModelScope.launch { repository.toggle(id, today.epochDay()) } }
    fun onDelete(id: String) { viewModelScope.launch { repository.delete(id) } }

    private fun Habit.toRow(day: Long) = HabitRow(id, name, streak(day), doneToday = day in doneDays)
}
