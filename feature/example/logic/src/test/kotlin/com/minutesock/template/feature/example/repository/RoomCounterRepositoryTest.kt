package com.minutesock.template.feature.example.repository

import com.minutesock.template.data.local.GameDatabase
import com.minutesock.template.data.local.dao.CounterDao
import com.minutesock.template.data.local.model.ModelCounter
import com.minutesock.template.data.local.model.ModelCounterWithInventory
import com.minutesock.template.data.local.model.ModelInventoryItem
import com.minutesock.template.data.local.getGameDatabase
import com.minutesock.template.data.local.getTestGameDatabase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import java.nio.file.Files
import java.util.concurrent.Executors
import kotlin.test.*

class RoomCounterRepositoryTest {
    @Test
    fun allSectionsSurviveClosingAndReopeningTheDatabase() = runBlocking<Unit> {
        val directory = Files.createTempDirectory("template-counter-test")
        val path = directory.resolve("game.db").toString()
        try {
            getGameDatabase(path).useDatabase { db ->
                val repository = RoomCounterRepository(db.counterDao())
                assertEquals(CounterSnapshot(), repository.initialize())
                repeat(7) { repository.increment() }
                repository.addInventoryItem()
                repository.addInventoryItem()
                repeat(3) { repository.gainExperience() }
                assertEquals(CounterSnapshot(7, listOf(1, 2), 30), repository.observe().first())
            }
            getGameDatabase(path).useDatabase { db ->
                val repository = RoomCounterRepository(db.counterDao())
                assertEquals(CounterSnapshot(7, listOf(1, 2), 30), repository.initialize())
                repository.addInventoryItem()
                repository.addInventoryItem()
                assertEquals(CounterSnapshot(7, listOf(1, 2, 3), 30), repository.observe().first())
            }
        } finally {
            directory.toFile().deleteRecursively()
        }
    }

    @Test
    fun concurrentActionsDoNotLoseUpdatesOrExceedInventoryCapacity() = runBlocking<Unit> {
        getTestGameDatabase().useDatabase { db ->
            val repository = RoomCounterRepository(db.counterDao())
            repository.initialize()
            coroutineScope {
                repeat(30) {
                    launch { repository.increment() }
                    launch { repository.gainExperience() }
                    launch { repository.addInventoryItem() }
                }
            }
            assertEquals(CounterSnapshot(30, listOf(1, 2, 3), 300), repository.observe().first())
        }
    }

    @Test
    fun repositoryDispatchesDaoWorkAndFlowMappingOffTheCallerThread() = runBlocking<Unit> {
        Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "repository-test-io") }
            .asCoroutineDispatcher().use { io ->
                val calls = mutableListOf<String>()
                val dao = object : CounterDao() {
                    fun record(call: String) {
                        assertEquals("repository-test-io", Thread.currentThread().name.substringBefore(" @"))
                        calls += call
                    }
                    override suspend fun insertDefault(counter: ModelCounter) { record("initialize") }
                    override suspend fun select(): ModelCounterWithInventory {
                        record("select")
                        return ModelCounterWithInventory(ModelCounter(), emptyList())
                    }
                    override fun observe() = flow {
                        record("observe")
                        emit(ModelCounterWithInventory(ModelCounter(), emptyList()))
                    }
                    override suspend fun increment() { record("increment") }
                    override suspend fun gainExperience(points: Int) { record("experience") }
                    override suspend fun insertItem(item: ModelInventoryItem) { record("inventory") }
                }
                val repository = RoomCounterRepository(dao, io)
                repository.initialize()
                repository.increment()
                repository.addInventoryItem()
                repository.gainExperience()
                assertEquals(CounterSnapshot(), repository.observe().first())
                assertEquals(listOf("initialize", "select", "increment", "select", "inventory", "experience", "observe"), calls)
            }
    }
}

private inline fun <T> GameDatabase.useDatabase(block: (GameDatabase) -> T): T = try {
    block(this)
} finally {
    close()
}
