package drills

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SaveStateHolder(private val scope: CoroutineScope, private val save: suspend () -> Unit) {
    private val _state = MutableStateFlow(SaveState())
    val state: StateFlow<SaveState> = _state.asStateFlow()

    fun onSaveClicked() {
        // Set the flag before launching, so a second click in the same frame sees it.
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true) }
        scope.launch {
            val message = try {
                save()
                "Saved"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Could not save"
            }
            _state.update { it.copy(isSaving = false, message = message) }
        }
    }

    fun onMessageShown() = _state.update { it.copy(message = null) }
}
