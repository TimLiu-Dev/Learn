package dev.fieldnotes.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import dev.fieldnotes.Session
import kotlinx.coroutines.launch
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Serializable data object NoteList : NavKey
@Serializable data class Editor(val id: String?) : NavKey

private val navConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) { subclass(NoteList::class); subclass(Editor::class) }
    }
}

@Composable
fun App() {
    val backStack = rememberNavBackStack(navConfig, NoteList)
    val goBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    MaterialTheme(if (isSystemInDarkTheme()) darkColorScheme(Color(0xFFFFB77C)) else lightColorScheme(Color(0xFF8B4F16))) {
        NavDisplay(
            backStack = backStack,
            onBack = goBack,
            // These give every screen its own ViewModels, cleared when the screen is popped.
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<NoteList> {
                    val viewModel = koinViewModel<NotesViewModel>()
                    val session = koinInject<Session>()
                    val scope = rememberCoroutineScope()
                    val state by viewModel.state.collectAsStateWithLifecycle()
                    NotesScreen(
                        state = state,
                        onSearch = viewModel::onSearch,
                        onRefresh = viewModel::onRefresh,
                        onToggle = viewModel::onToggle,
                        onOpen = { backStack.add(Editor(it)) },
                        onSignIn = {
                            scope.launch {
                                // If the token cannot be stored, the refresh shows that you are still signed out.
                                try { session.signIn() } catch (e: IOException) { }
                                viewModel.onRefresh()
                            }
                        },
                    )
                }
                entry<Editor> { key ->
                    val viewModel = koinViewModel<EditorViewModel> { parametersOf(key.id) }
                    val state by viewModel.state.collectAsStateWithLifecycle()
                    EditorScreen(
                        state = state,
                        onTitle = viewModel::onTitle,
                        onBody = viewModel::onBody,
                        onDismissLostText = viewModel::onDismissLostText,
                        onDelete = { viewModel.onDelete(); goBack() },
                        onBack = goBack,
                    )
                }
            },
        )
    }
}
