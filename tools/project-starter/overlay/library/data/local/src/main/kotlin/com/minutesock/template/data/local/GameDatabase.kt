package com.minutesock.template.data.local

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.minutesock.template.data.local.dao.SettingsDao
import com.minutesock.template.data.local.model.ModelSettings
import kotlinx.coroutines.Dispatchers

@Database(entities = [ModelSettings::class], version = 1)
abstract class GameDatabase : RoomDatabase() {
    abstract fun settingsDao(): SettingsDao
}

/** App resolves user://game.db and owns this database's lifetime. Add migrations when increasing version. */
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
