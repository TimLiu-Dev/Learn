package dev.tally

import androidx.compose.ui.window.ComposeUIViewController
import dev.tally.ui.App
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
private val container by lazy {
    val documents = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory, inDomain = NSUserDomainMask,
        appropriateForURL = null, create = true, error = null,
    )
    AppContainer(requireNotNull(documents?.path) + "/tally.preferences_pb")
}

/** Called from Swift as MainViewControllerKt.MainViewController(). */
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun MainViewController() = ComposeUIViewController { App(container) }
