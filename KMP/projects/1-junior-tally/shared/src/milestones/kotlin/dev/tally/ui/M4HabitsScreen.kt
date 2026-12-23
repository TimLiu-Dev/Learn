package dev.tally.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.tally.HabitsState

/**
 * MILESTONE 4 - shared UI (lessons 9 to 12)
 *
 *  - Empty list: show empty_title and empty_body. Show neither while loading.
 *  - Each habit: its name, its streak (plural resource), and a Checkbox.
 *    Give the checkbox a contentDescription from mark_done / mark_not_done so
 *    TalkBack and VoiceOver can say which habit it belongs to.
 *  - A text field with test tag "new_habit" and an Add button, disabled while the text is blank.
 *    Clear the field after adding.
 *  - Tapping a row calls onOpen(id). Use a LazyColumn with key = { it.id }.
 *
 * Run: ./gradlew :shared:jvmTest --tests "*M4*"
 */
@Composable
fun HabitsScreen(
    state: HabitsState,
    onAdd: (String) -> Unit,
    onToggle: (String) -> Unit,
    onOpen: (String) -> Unit,
) {
    Text("The app runs! Build this screen in milestone 4.", Modifier.safeDrawingPadding().padding(24.dp))
}
