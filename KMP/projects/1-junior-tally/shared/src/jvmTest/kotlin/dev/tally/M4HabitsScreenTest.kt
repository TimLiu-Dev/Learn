package dev.tally

import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.tally.ui.HabitsScreen
import java.util.Locale
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class M4HabitsScreenTest {
    @BeforeTest fun english() = Locale.setDefault(Locale.ENGLISH)

    private val rows = listOf(HabitRow("1", "Read", 1, false), HabitRow("2", "Run", 4, true))

    @Test fun empty_state_waits_for_loading() = runComposeUiTest {
        setContent { HabitsScreen(HabitsState(isLoading = true), {}, {}, {}) }
        onNodeWithText("No habits yet").assertDoesNotExist()
    }

    @Test fun shows_the_empty_state() = runComposeUiTest {
        setContent { HabitsScreen(HabitsState(isLoading = false), {}, {}, {}) }
        onNodeWithText("No habits yet").assertIsDisplayed()
    }

    @Test fun rows_have_plurals_and_spoken_labels() = runComposeUiTest {
        val toggled = mutableListOf<String>(); val opened = mutableListOf<String>()
        setContent { HabitsScreen(HabitsState(false, rows), {}, { toggled += it }, { opened += it }) }
        onNodeWithText("1 day streak", substring = true).assertIsDisplayed()
        onNodeWithText("4 days streak", substring = true).assertIsDisplayed()
        onNodeWithContentDescription("Mark Read done today").performClick()
        onNodeWithContentDescription("Mark Run not done today").assertIsOn()
        onNodeWithText("Run").performClick()
        assertEquals(listOf("1"), toggled); assertEquals(listOf("2"), opened)
    }

    @Test fun adding_clears_the_field() = runComposeUiTest {
        val added = mutableListOf<String>()
        setContent { HabitsScreen(HabitsState(false), { added += it }, {}, {}) }
        onNodeWithText("Add").assertIsNotEnabled()
        onNodeWithTag("new_habit").performTextInput("Stretch")
        onNodeWithText("Add").assertIsEnabled().performClick()
        assertEquals(listOf("Stretch"), added)
        onNodeWithText("Add").assertIsNotEnabled()
    }
}
