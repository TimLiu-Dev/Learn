package dev.fieldnotes.di

import dev.fieldnotes.Session
import dev.fieldnotes.demo.DemoServer
import dev.fieldnotes.local.AppDatabase
import dev.fieldnotes.local.RoomNotesRepository
import dev.fieldnotes.model.NotesRepository
import dev.fieldnotes.remote.KtorNotesRemote
import dev.fieldnotes.remote.NotesRemote
import dev.fieldnotes.remote.notesHttpClient
import dev.fieldnotes.sync.SyncEngine
import dev.fieldnotes.ui.EditorViewModel
import dev.fieldnotes.ui.NotesViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

private const val BASE_URL = "https://demo.fieldnotes.dev"

/** Everything that is the same on both platforms. */
val sharedModule = module {
    single { CoroutineScope(SupervisorJob() + Dispatchers.Main) } // lives as long as the app
    single { DemoServer() }
    single { notesHttpClient(get<DemoServer>().engine, get(), BASE_URL) }
    single<NotesRemote> { KtorNotesRemote(get(), BASE_URL) }
    single { get<AppDatabase>().notes() }
    single<NotesRepository> { RoomNotesRepository(get(), get()) }
    single { SyncEngine(get(), get()) }
    single { Session(get(), get(), get()) }
    viewModel { NotesViewModel(get(), get<SyncEngine>()::sync) }
    viewModel { params -> EditorViewModel(params.getOrNull(), get(), get()) }
}

/** The platform module must provide AppDatabase, TokenStore and SyncScheduler. */
fun initKoin(platform: Module, extra: KoinAppDeclaration = {}) = startKoin {
    extra()
    modules(sharedModule, platform)
}
