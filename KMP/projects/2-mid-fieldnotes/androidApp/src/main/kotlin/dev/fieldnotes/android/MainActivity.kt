package dev.fieldnotes.android

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.fieldnotes.di.initKoin
import dev.fieldnotes.platform.WorkManagerScheduler
import dev.fieldnotes.platform.androidModule
import dev.fieldnotes.ui.App

class FieldNotesApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(androidModule(this))
        WorkManagerScheduler(this).schedulePeriodic()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}
