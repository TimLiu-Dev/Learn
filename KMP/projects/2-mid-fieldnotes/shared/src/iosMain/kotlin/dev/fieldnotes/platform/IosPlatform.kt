package dev.fieldnotes.platform

import androidx.compose.ui.window.ComposeUIViewController
import androidx.room3.Room
import dev.fieldnotes.di.initKoin
import dev.fieldnotes.local.AppDatabase
import dev.fieldnotes.local.buildAppDatabase
import dev.fieldnotes.model.SyncOutcome
import dev.fieldnotes.model.SyncScheduler
import dev.fieldnotes.remote.TokenStore
import dev.fieldnotes.sync.SyncEngine
import dev.fieldnotes.ui.App
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import platform.BackgroundTasks.BGAppRefreshTaskRequest
import platform.BackgroundTasks.BGTaskScheduler
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dateWithTimeIntervalSinceNow
import kotlin.time.Duration.Companion.seconds

private val iosModule = module {
    single { Room.databaseBuilder<AppDatabase>(databasePath()).buildAppDatabase(Dispatchers.IO) }
    single<TokenStore> { KeychainTokenStore() }
    single<SyncScheduler> { IosSyncScheduler { get() } }
}

@OptIn(ExperimentalForeignApi::class)
private fun databasePath(): String {
    val folder = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory, inDomain = NSUserDomainMask,
        appropriateForURL = null, create = true, error = null,
    )
    return requireNotNull(folder?.path) + "/notes.db"
}

/** Uploads straight away while the app is open, and asks iOS for time later in case it is closed. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosSyncScheduler(private val engine: () -> SyncEngine) : SyncScheduler {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun requestSync() {
        scope.launch { engine().sync() }
        scheduleRefresh()
    }

    fun scheduleRefresh() {
        val request = BGAppRefreshTaskRequest(REFRESH_TASK_ID).apply {
            earliestBeginDate = NSDate.dateWithTimeIntervalSinceNow(15.0 * 60) // a hint, not a promise
        }
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            val accepted = BGTaskScheduler.sharedScheduler.submitTaskRequest(request, error.ptr)
            // Always fails on the simulator. On a phone it usually means that Info.plist is wrong.
            if (!accepted) println("No background refresh: ${error.value?.localizedDescription}")
        }
    }
}

const val REFRESH_TASK_ID = "dev.fieldnotes.refresh"

// ---- Entry points for Swift ----

fun startApp() { initKoin(iosModule) }

@Suppress("FunctionName")
fun MainViewController() = ComposeUIViewController { App() }

/** Swift sees `try await IosPlatformKt.runBackgroundSync()`. Returns true when nothing is left to do. */
suspend fun runBackgroundSync(): Boolean {
    (KoinPlatform.getKoin().get<SyncScheduler>() as IosSyncScheduler).scheduleRefresh()
    // iOS gives about 30 seconds, and cancelling the Swift task does not reach this coroutine. So stop in time.
    return withTimeoutOrNull(25.seconds) { KoinPlatform.getKoin().get<SyncEngine>().sync() } is SyncOutcome.Done
}
