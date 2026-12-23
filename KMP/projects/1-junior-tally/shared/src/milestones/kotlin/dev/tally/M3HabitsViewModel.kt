package dev.tally

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class HabitRow(val id: String, val name: String, val streak: Int, val doneToday: Boolean)
data class HabitsState(val isLoading: Boolean = true, val rows: List<HabitRow> = emptyList())

/**
 * MILESTONE 3 - state (lessons 7 and 8)
 *
 *  - Turn repository.habits into HabitsState with stateIn(viewModelScope, WhileSubscribed(5_000), ...).
 *  - isLoading is true only until the first list arrives.
 *  - Read today from the injected Today, never from the clock.
 *
 * Run: ./gradlew :shared:jvmTest --tests "*M3*"
 */
class HabitsViewModel(private val repository: HabitRepository, private val today: Today) : ViewModel() {
    val state: StateFlow<HabitsState> = MutableStateFlow(HabitsState())
    fun onAdd(name: String) {}
    fun onToggle(id: String) {}
    fun onDelete(id: String) {}
}
