package dev.pulse.android

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.pulse.incidents.IncidentRow
import dev.pulse.incidents.IncidentsState
import dev.pulse.model.Incident
import dev.pulse.model.IncidentStatus
import dev.pulse.rollout.MigratingLoader
import dev.pulse.rollout.MigrationEvent
import dev.pulse.rollout.Mode
import dev.pulse.rollout.RolloutConfig
import dev.pulse.rollout.modeFor
import dev.pulse.sdk.PulseSdk
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) { PulseApp() }
        }
    }
}

class PulseViewModel : ViewModel() {
    val sdk = PulseSdk.demo()
    val events = mutableStateListOf<MigrationEvent>()
    // A real app gets both values from its config service and login.
    val startMode = RolloutConfig(shadowPercent = 100, sharedPercent = 0).modeFor("incidents", "demo-user")

    private val legacy = LegacyIncidents()
    val loader = MigratingLoader(
        legacy = legacy::load,
        shared = {
            while (sdk.incidents.currentState.rows.isEmpty()) delay(100)
            sdk.incidents.currentState.rows.map { it.incident }
        },
        key = Incident::id,
        scope = viewModelScope,
        report = { Log.w("Migration", "$it"); events += it },
    )

    override fun onCleared() = sdk.close()
}

/** The three stages of the migration in one screen. The chips replace a remote flag. */
@Composable
fun PulseApp(viewModel: PulseViewModel = viewModel { PulseViewModel() }) {
    var mode by remember { mutableStateOf(viewModel.startMode) }
    val client = viewModel.sdk.incidents
    var live by remember { mutableStateOf(client.currentState) }
    var loaded by remember { mutableStateOf(emptyList<Incident>()) }

    DisposableEffect(client) {
        val subscription = client.observe { live = it }
        onDispose { subscription.cancel() }
    }
    LaunchedEffect(mode) { if (mode != Mode.SHARED) loaded = viewModel.loader.load(mode) }

    val state = if (mode == Mode.SHARED) live else IncidentsState(loaded.map { IncidentRow(it, false) }, isLive = false)
    Scaffold { insets ->
        Column(Modifier.padding(insets).padding(16.dp)) {
            Text("Incidents", style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Mode.entries.forEach { FilterChip(mode == it, { mode = it }, { Text(it.name.lowercase()) }) }
            }
            Text(if (state.isLive) "Live" else "Not live. This list may be old.")
            state.failedId?.let { TextButton(onClick = client::dismissError) { Text("Could not acknowledge $it. Dismiss") } }
            LazyColumn(Modifier.weight(1f)) {
                items(state.rows, key = { it.incident.id }) { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(row.incident.title, style = MaterialTheme.typography.titleMedium)
                            Text("${row.incident.severity} / ${row.incident.status}${if (row.isSaving) " (saving)" else ""}")
                        }
                        if (mode == Mode.SHARED && row.incident.status == IncidentStatus.OPEN) {
                            Button(onClick = { client.acknowledge(row.incident.id) }) { Text("Acknowledge") }
                        }
                    }
                }
            }
            viewModel.events.lastOrNull()?.let { Text("Last migration report: $it", style = MaterialTheme.typography.bodySmall) }
        }
    }
}
