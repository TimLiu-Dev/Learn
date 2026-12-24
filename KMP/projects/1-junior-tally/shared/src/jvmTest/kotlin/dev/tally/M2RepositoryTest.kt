package dev.tally

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import kotlin.test.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath

class M2RepositoryTest {
    private val file = File.createTempFile("tally", ".preferences_pb").apply { delete() }
    @AfterTest fun cleanUp() { file.delete() }

    private fun TestScope.open(job: Job = Job()) = PreferenceDataStoreFactory.createWithPath(
        scope = CoroutineScope(backgroundScope.coroutineContext + job),
    ) { file.path.toPath() }

    @Test fun adds_and_trims() = runTest {
        val repo = DataStoreHabitRepository(open())
        repo.add("  Read "); repo.add("   ")
        assertEquals(listOf("Read"), repo.habits.first().map { it.name })
    }

    @Test fun a_damaged_file_does_not_stop_the_app() = runBlocking {
        file.writeText("this is not a preferences file")
        val habits = AppContainer(file.path).habits
        habits.add("Read"); assertEquals(listOf("Read"), habits.habits.first().map { it.name })
    }

    @Test fun toggles_and_deletes_only_the_chosen_habit() = runTest {
        val repo = DataStoreHabitRepository(open())
        repo.add("Read"); repo.add("Run")
        val (read, run) = repo.habits.first()
        assertNotEquals(read.id, run.id)
        repo.toggle(read.id, 10); repo.toggle(read.id, 11); repo.toggle(read.id, 10)
        assertEquals(listOf(setOf(11L), emptySet()), repo.habits.first().map { it.doneDays })
        repo.delete(run.id)
        assertEquals(listOf("Read"), repo.habits.first().map { it.name })
    }

    @Test fun survives_a_restart() = runTest {
        val firstRun = Job()
        DataStoreHabitRepository(open(firstRun)).add("Read")
        firstRun.cancelAndJoin()
        assertEquals(listOf("Read"), DataStoreHabitRepository(open()).habits.first().map { it.name })
    }

    @Test fun damaged_data_does_not_crash() = runTest {
        val store = open()
        store.edit { it[stringPreferencesKey("habits")] = "{not json" }
        val repo = DataStoreHabitRepository(store)
        assertEquals(emptyList(), repo.habits.first())
        repo.add("Read")
        assertEquals(1, repo.habits.first().size)
    }
}
