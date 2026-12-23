package dev.tally.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tally.HabitRow
import dev.tally.HabitsState
import dev.tally.resources.Res
import dev.tally.resources.add
import dev.tally.resources.app_title
import dev.tally.resources.empty_body
import dev.tally.resources.empty_title
import dev.tally.resources.mark_done
import dev.tally.resources.mark_not_done
import dev.tally.resources.new_habit
import dev.tally.resources.streak
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
    state: HabitsState,
    onAdd: (String) -> Unit,
    onToggle: (String) -> Unit,
    onOpen: (String) -> Unit,
) {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(Res.string.app_title)) }) }) { insets ->
        Column(Modifier.padding(insets).imePadding().padding(horizontal = 16.dp)) {
            NewHabitField(onAdd)
            if (!state.isLoading && state.rows.isEmpty()) {
                Text(stringResource(Res.string.empty_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(Res.string.empty_body))
            }
            LazyColumn {
                items(state.rows, key = { it.id }) { row ->
                    HabitItem(row, onToggle = { onToggle(row.id) }, onOpen = { onOpen(row.id) })
                }
            }
        }
    }
}

@Composable
private fun NewHabitField(onAdd: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(Res.string.new_habit)) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("new_habit"),
        )
        Button(
            onClick = { onAdd(name); name = "" },
            enabled = name.isNotBlank(),
            modifier = Modifier.padding(start = 12.dp),
        ) { Text(stringResource(Res.string.add)) }
    }
}

@Composable
private fun HabitItem(row: HabitRow, onToggle: () -> Unit, onOpen: () -> Unit) {
    val action = stringResource(if (row.doneToday) Res.string.mark_not_done else Res.string.mark_done, row.name)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(row.name, style = MaterialTheme.typography.titleMedium)
            Text(pluralStringResource(Res.plurals.streak, row.streak, row.streak))
        }
        Checkbox(
            checked = row.doneToday,
            onCheckedChange = { onToggle() },
            modifier = Modifier.semantics { contentDescription = action },
        )
    }
}
