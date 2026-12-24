package dev.tally.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import dev.tally.AppContainer
import androidx.savedstate.serialization.SavedStateConfiguration
import dev.tally.HabitsViewModel
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Serializable data object HabitList : NavKey
@Serializable data class HabitDetail(val id: String) : NavKey

// Every screen key is listed here. A missing one crashes when the system saves the back stack.
private val navConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(HabitList::class)
            subclass(HabitDetail::class)
        }
    }
}

@Composable
fun App(container: AppContainer) {
    val viewModel = viewModel { HabitsViewModel(container.habits, container.today) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // In Navigation 3 the back stack is a list you own. This one also survives rotation and process death.
    val backStack = rememberNavBackStack(navConfig, HabitList)
    val goBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

    TallyTheme {
        NavDisplay(
            backStack = backStack,
            onBack = goBack,
            entryProvider = entryProvider {
                entry<HabitList> {
                    HabitsScreen(
                        state = state,
                        onAdd = viewModel::onAdd,
                        onToggle = viewModel::onToggle,
                        onOpen = { backStack.add(HabitDetail(it)) },
                    )
                }
                entry<HabitDetail> { key ->
                    HabitDetailScreen(
                        row = state.rows.firstOrNull { it.id == key.id },
                        onBack = goBack,
                        onDelete = { viewModel.onDelete(key.id); goBack() },
                    )
                }
            },
        )
    }
}
