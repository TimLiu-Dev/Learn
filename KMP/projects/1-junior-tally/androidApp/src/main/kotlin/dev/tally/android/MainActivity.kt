package dev.tally.android

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.tally.AppContainer
import dev.tally.ui.App

class TallyApplication : Application() {
    val container by lazy { AppContainer(filesDir.resolve("tally.preferences_pb").absolutePath) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as TallyApplication).container
        setContent { App(container) }
    }
}
