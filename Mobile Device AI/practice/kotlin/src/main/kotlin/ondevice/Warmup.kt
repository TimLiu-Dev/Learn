package ondevice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** What the screen shows for one question. */
sealed interface AnswerState {
    data object Empty : AnswerState
    data object Loading : AnswerState
    data class Done(val text: String) : AnswerState
    data class Failed(val message: String) : AnswerState
}

/**
 * Warm-up before L04, exercise 1 (10 minutes). Tokens arrive one by one, but the screen needs the
 * full text so far: "Hel", "lo" becomes "Hel", "Hello".
 */
fun growingText(tokens: Flow<String>): Flow<String> = TODO("Warm-up")

/**
 * Warm-up before L04, exercise 2 (15 minutes). First emits Loading, then Done with the answer.
 * If [ask] throws, emit Failed with its message. But if the user cancels, do not emit Failed:
 * a cancelled coroutine must stay cancelled.
 */
fun answerStates(question: String, ask: suspend (String) -> String): Flow<AnswerState> = TODO("Warm-up")

/**
 * Warm-up before L04, exercise 3 (20 minutes). The state for one screen, like in a ViewModel.
 * [send] starts [answerStates] in [scope] and returns at once. A new question cancels the old one,
 * so an old answer never appears later.
 */
class AnswerHolder(private val scope: CoroutineScope, private val ask: suspend (String) -> String) {
    val state: StateFlow<AnswerState> get() = TODO("Warm-up")
    fun send(question: String): Unit = TODO("Warm-up")
}
