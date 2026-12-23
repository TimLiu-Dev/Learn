package dev.fieldnotes.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

// Strings are inline to keep the focus on data. Move them to resources as you did in Tally.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    state: NotesState,
    onSearch: (String) -> Unit,
    onRefresh: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onOpen: (String?) -> Unit,
    onSignIn: () -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Field notes") }) },
        floatingActionButton = { ExtendedFloatingActionButton(onClick = { onOpen(null) }) { Text("New note") } },
    ) { insets ->
        Column(Modifier.padding(insets).imePadding().padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = onSearch,
                label = { Text("Search") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("search"),
            )
            when (state.banner) {
                Banner.OFFLINE -> Text("Offline. Your changes are saved here and will upload later.", Modifier.padding(vertical = 12.dp))
                Banner.SIGNED_OUT -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Sign in to sync.", Modifier.weight(1f))
                    TextButton(onClick = onSignIn) { Text("Sign in") }
                }
                Banner.REJECTED -> Text("The server refused some notes. Check their titles.", Modifier.padding(vertical = 12.dp))
                null -> Unit
            }
            PullToRefreshBox(state.isSyncing, onRefresh, Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(state.notes, key = { it.id }) { note ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onOpen(note.id) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = note.done,
                                onCheckedChange = { onToggle(note.id, it) },
                                modifier = Modifier.semantics { contentDescription = "${note.title} done" },
                            )
                            Column(Modifier.weight(1f)) {
                                Text(note.title.ifBlank { "Untitled" }, style = MaterialTheme.typography.titleMedium)
                                if (note.lostText != null) Text("Changed in two places", color = MaterialTheme.colorScheme.error)
                                else if (note.isPending) Text("Waiting to upload", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    state: EditorState,
    onTitle: (String) -> Unit,
    onBody: (String) -> Unit,
    onDismissLostText: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Note") },
            navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            actions = { TextButton(onClick = onDelete) { Text("Delete") } },
        )
    }) { insets ->
        Column(Modifier.padding(insets).imePadding().padding(16.dp)) {
            state.lostText?.let { lost ->
                Card(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Someone else changed this too. Your version was:", style = MaterialTheme.typography.titleSmall)
                        Text(lost)
                        TextButton(onClick = onDismissLostText) { Text("Got it") }
                    }
                }
            }
            OutlinedTextField(state.title, onTitle, Modifier.fillMaxWidth().testTag("title"), label = { Text("Title") })
            OutlinedTextField(
                state.body, onBody, Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp).testTag("body"),
                label = { Text("Details") },
            )
        }
    }
}
