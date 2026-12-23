package dev.fieldnotes

import dev.fieldnotes.di.sharedModule
import dev.fieldnotes.local.AppDatabase
import dev.fieldnotes.model.NotesRepository
import dev.fieldnotes.model.SyncScheduler
import dev.fieldnotes.remote.TokenStore
import dev.fieldnotes.sync.SyncEngine
import dev.fieldnotes.ui.EditorViewModel
import dev.fieldnotes.ui.NotesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.*

/** Koin finds missing dependencies when the app runs. This test finds them on your machine instead. */
@OptIn(ExperimentalCoroutinesApi::class)
class WiringTest {
    @Test fun the_whole_graph_can_be_created() {
        val platform = module {
            single<AppDatabase> { memoryDatabase() }
            single<TokenStore> { MemoryTokenStore(null) }
            single<SyncScheduler> { SyncScheduler { } }
        }
        val koin = koinApplication { modules(sharedModule, platform) }.koin
        assertNotNull(koin.get<NotesRepository>()); assertNotNull(koin.get<SyncEngine>()); assertNotNull(koin.get<Session>())
        Dispatchers.setMain(StandardTestDispatcher()) // ViewModels need a main thread
        try {
            assertNotNull(koin.get<NotesViewModel>()); assertNotNull(koin.get<EditorViewModel> { parametersOf(null) })
        } finally { Dispatchers.resetMain(); koin.get<AppDatabase>().close() }
    }
}
