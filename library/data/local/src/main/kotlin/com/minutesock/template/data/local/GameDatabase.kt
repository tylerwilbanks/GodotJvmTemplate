package com.minutesock.template.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.minutesock.template.data.local.dao.CounterDao
import com.minutesock.template.data.local.model.ModelCounter
import com.minutesock.template.data.local.model.ModelInventoryItem
import kotlinx.coroutines.Dispatchers

@Database(entities = [ModelCounter::class, ModelInventoryItem::class], version = 1)
abstract class GameDatabase : RoomDatabase() {
    abstract fun counterDao(): CounterDao
}

/** App resolves Godot's user:// path and Android native library directory. */
fun getGameDatabase(path: String, nativeLibraryDirectory: String? = null): GameDatabase {
    if (nativeLibraryDirectory != null) {
        System.setProperty("androidx.sqlite.driver.bundled.path", nativeLibraryDirectory)
    }
    return Room.databaseBuilder<GameDatabase>(path)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}

fun getTestGameDatabase(): GameDatabase = Room.inMemoryDatabaseBuilder<GameDatabase>()
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(Dispatchers.IO)
    .build()
