package dev.fieldnotes.local

import androidx.room3.ConstructedBy
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.Transaction
import androidx.room3.Upsert
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val done: Boolean,
    /** Server version this row is based on. 0 = the server has not confirmed it yet. */
    val version: Long = 0,
    /** The fields as they were at [version], as JSON. A three-way merge needs them. */
    val baseJson: String? = null,
    /** True while there are local changes the server does not have. */
    val dirty: Boolean = true,
    /** Deleted here, but the server has not been told yet. */
    val deleted: Boolean = false,
    /** The NoteChange we sent, as JSON, until the server answers. If the answer is lost, send exactly this again. */
    val sentJson: String? = null,
    /** Added in schema version 2. */
    val lostText: String? = null,
)

@Entity(tableName = "sync_state")
data class SyncStateEntity(@PrimaryKey val id: Int = 0, val cursor: String?)

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE deleted = 0 ORDER BY done, title COLLATE NOCASE, id")
    fun observeVisible(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun get(id: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE dirty = 1 ORDER BY id")
    suspend fun dirty(): List<NoteEntity>

    @Upsert
    suspend fun put(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun remove(id: String)

    @Query("SELECT cursor FROM sync_state WHERE id = 0")
    suspend fun cursor(): String?

    @Upsert
    suspend fun putState(state: SyncStateEntity)

    /** Read, change and write as one step. Return null from [change] to delete the row. */
    @Transaction
    suspend fun update(id: String, change: suspend (NoteEntity?) -> NoteEntity?) {
        val before = get(id)
        val after = change(before)
        if (after != null) put(after) else if (before != null) remove(id)
    }

    @Transaction
    suspend fun inTransaction(block: suspend () -> Unit) = block()
}

@Database(entities = [NoteEntity::class, SyncStateEntity::class], version = 2)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun notes(): NoteDao
}

// Room generates the actual objects. iOS has no reflection, so it cannot find the database class without this.
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

fun RoomDatabase.Builder<AppDatabase>.buildAppDatabase(queryContext: CoroutineContext): AppDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(queryContext)
        .addMigrations(Migration1To2)
        .build()
