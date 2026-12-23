package dev.tally

import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.*

private class FakeHabits(initial: List<Habit>?) : HabitRepository {
    val list = MutableStateFlow(initial)
    override val habits = list.filterNotNull()
    override suspend fun add(name: String) = list.update { it.orEmpty() + Habit(name, name) }
    override suspend fun delete(id: String) = list.update { l -> l?.filterNot { it.id == id } }
    override suspend fun toggle(id: String, day: Long) = list.update { l ->
        l?.map { if (it.id == id) it.copy(doneDays = it.doneDays + day) else it }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class M3ViewModelTest {
    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    @Test fun loads_then_shows_rows() = runTest {
        val repo = FakeHabits(null)
        HabitsViewModel(repo) { 10 }.state.test {
            assertEquals(HabitsState(isLoading = true), awaitItem())
            repo.list.value = listOf(Habit("1", "Read", setOf(9, 10)), Habit("2", "Run", setOf(9)))
            assertEquals(
                HabitsState(false, listOf(HabitRow("1", "Read", 2, true), HabitRow("2", "Run", 1, false))),
                awaitItem(),
            )
        }
    }

    @Test fun user_actions_reach_the_repository() = runTest {
        val viewModel = HabitsViewModel(FakeHabits(emptyList())) { 10 }
        viewModel.state.test {
            assertTrue(awaitItem().isLoading)
            assertEquals(HabitsState(false), awaitItem())
            viewModel.onAdd("Read")
            assertEquals(HabitRow("Read", "Read", 0, false), awaitItem().rows.single())
            viewModel.onToggle("Read")
            assertEquals(HabitRow("Read", "Read", 1, true), awaitItem().rows.single())
            viewModel.onDelete("Read")
            assertEquals(emptyList(), awaitItem().rows)
        }
    }
}
