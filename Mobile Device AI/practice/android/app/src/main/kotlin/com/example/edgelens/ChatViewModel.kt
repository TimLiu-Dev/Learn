package com.example.edgelens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatState(
    val question: String = "",
    val answer: String = "",
    val running: Boolean = false,
    val error: String? = null,
)

class ChatViewModel(private val model: TextModel) : ViewModel() {
    private val _state = MutableStateFlow(ChatState())
    val state = _state.asStateFlow()
    private var job: Job? = null

    fun ask(question: String) {
        if (question.isBlank() || _state.value.running) return
        _state.value = ChatState(question = question, running = true)
        job = viewModelScope.launch {
            try {
                model.answer(question).collect { piece -> _state.update { it.copy(answer = it.answer + piece) } }
            } catch (e: CancellationException) {
                throw e // Stop was pressed. This is not an error.
            } catch (e: Exception) {
                _state.update { it.copy(error = "The model could not answer. Please try again.") }
            } finally {
                _state.update { it.copy(running = false) }
            }
        }
    }

    fun stop() {
        job?.cancel()
    }
}
