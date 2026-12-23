package drills

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * A state holder for a Save button.
 *  - onSaveClicked(): isSaving = true, call save(), then isSaving = false with
 *    message "Saved", or "Could not save" if save() throws.
 *  - A second click while saving does nothing.
 *  - The message stays in the state until the UI calls onMessageShown().
 */
class SaveStateHolder(private val scope: CoroutineScope, private val save: suspend () -> Unit) {
    val state: StateFlow<SaveState> = MutableStateFlow(SaveState())

    fun onSaveClicked() { TODO("Lesson 08") }

    fun onMessageShown() { TODO("Lesson 08") }
}
