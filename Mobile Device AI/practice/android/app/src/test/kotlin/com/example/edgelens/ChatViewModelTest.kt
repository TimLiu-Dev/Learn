package com.example.edgelens

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun `shows the full answer`() = runTest(dispatcher) {
        val viewModel = ChatViewModel(FakeTextModel())
        viewModel.ask("Hi")
        assertTrue(viewModel.state.value.running)
        advanceUntilIdle()
        assertFalse(viewModel.state.value.running)
        assertTrue(viewModel.state.value.answer.startsWith("This is a fake answer to \"Hi\""))
    }

    @Test fun `stop keeps the text and shows no error`() = runTest(dispatcher) {
        val viewModel = ChatViewModel(FakeTextModel())
        viewModel.ask("Hi")
        advanceTimeBy(700)
        viewModel.stop()
        advanceUntilIdle()
        val state = viewModel.state.value
        assertTrue(state.answer.isNotEmpty())
        assertFalse(state.running)
        assertEquals(null, state.error)
    }

    @Test fun `a failing model gives a message, not a crash`() = runTest(dispatcher) {
        val broken = object : TextModel {
            override fun answer(prompt: String): Flow<String> = flow { error("native error") }
        }
        val viewModel = ChatViewModel(broken)
        viewModel.ask("Hi")
        advanceUntilIdle()
        assertNotNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.running)
    }
}
