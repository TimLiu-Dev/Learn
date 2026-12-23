package dev.fieldnotes

import androidx.room3.Room
import dev.fieldnotes.local.AppDatabase
import dev.fieldnotes.local.buildAppDatabase
import kotlinx.coroutines.Dispatchers

fun memoryDatabase(): AppDatabase = Room.inMemoryDatabaseBuilder<AppDatabase>().buildAppDatabase(Dispatchers.IO)
