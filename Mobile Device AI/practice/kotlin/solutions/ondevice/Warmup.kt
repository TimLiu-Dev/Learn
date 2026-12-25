package ondevice

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.launch

sealed interface AnswerState {
    data object Empty : AnswerState
    data object Loading : AnswerState
    data class Done(val text: String) : AnswerState
    data class Failed(val message: String) : AnswerState
}

fun growingText(tokens: Flow<String>): Flow<String> =
    tokens.runningFold("") { text, token -> text + token }.drop(1) // drop the empty start value

fun answerStates(question: String, ask: suspend (String) -> String): Flow<AnswerState> = flow {
    emit(AnswerState.Loading)
    val result = try {
        AnswerState.Done(ask(question))
    } catch (e: CancellationException) {
        throw e // the user left: this is not an error
    } catch (e: Exception) {
        AnswerState.Failed(e.message ?: "Unknown error")
    }
    emit(result)
}

class AnswerHolder(private val scope: CoroutineScope, private val ask: suspend (String) -> String) {
    private val _state = MutableStateFlow<AnswerState>(AnswerState.Empty)
    val state: StateFlow<AnswerState> = _state.asStateFlow()
    private var job: Job? = null

    fun send(question: String) {
        job?.cancel()
        job = scope.launch { answerStates(question, ask).collect { _state.value = it } }
    }
}
