package ondevice

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WarmupTest {
    @Test fun `the text grows with each token`() = runTest {
        assertEquals(listOf("Hel", "Hello", "Hello!"), growingText(flowOf("Hel", "lo", "!")).toList())
    }

    @Test fun `shows loading and then the answer`() = runTest {
        assertEquals(
            listOf(AnswerState.Loading, AnswerState.Done("answer to why")),
            answerStates("why") { "answer to $it" }.toList(),
        )
    }

    @Test fun `an error becomes a state`() = runTest {
        val states = answerStates("why") { error("no model") }.toList()
        assertEquals(listOf(AnswerState.Loading, AnswerState.Failed("no model")), states)
    }

    @Test fun `cancelling is not an error`() = runTest {
        val states = mutableListOf<AnswerState>()
        assertFailsWith<CancellationException> {
            answerStates("why") { throw CancellationException("user left") }.collect { states += it }
        }
        assertEquals(listOf<AnswerState>(AnswerState.Loading), states)
    }

    @Test fun `a new question replaces the old one`() = runTest {
        val holder = AnswerHolder(backgroundScope) { delay(if (it == "slow") 1_000 else 100); "answer to $it" }
        val seen = mutableListOf<AnswerState>()
        backgroundScope.launch { holder.state.collect { seen += it } }
        runCurrent()
        assertEquals(AnswerState.Empty, holder.state.value)
        holder.send("slow")
        delay(50)
        assertEquals(AnswerState.Loading, holder.state.value)
        holder.send("fast")
        delay(5_000)
        assertEquals(AnswerState.Done("answer to fast"), holder.state.value)
        assertEquals(false, AnswerState.Done("answer to slow") in seen)
    }
}
