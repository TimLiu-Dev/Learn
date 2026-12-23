package dev.tally.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.tally.HabitRow
import dev.tally.resources.Res
import dev.tally.resources.back
import dev.tally.resources.delete
import dev.tally.resources.streak
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailScreen(row: HabitRow?, onBack: () -> Unit, onDelete: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(row?.name.orEmpty()) },
            navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) } },
        )
    }) { insets ->
        if (row != null) Column(Modifier.padding(insets).padding(24.dp)) {
            Text(
                pluralStringResource(Res.plurals.streak, row.streak, row.streak),
                style = MaterialTheme.typography.displaySmall,
            )
            OutlinedButton(onClick = onDelete, Modifier.padding(top = 24.dp)) {
                Text(stringResource(Res.string.delete))
            }
        }
    }
}
