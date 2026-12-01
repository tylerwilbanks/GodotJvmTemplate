package com.minutesock.template.feature.example.repository

import com.minutesock.template.data.local.dao.CounterDao
import com.minutesock.template.data.local.model.ModelCounter
import com.minutesock.template.data.local.model.ModelCounterWithInventory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Feature-owned domain snapshot; Room models never enter controller state. */
data class CounterSnapshot(
    val count: Int = 0,
    val itemIds: List<Int> = emptyList(),
    val experience: Int = 0,
) {
    companion object {
        const val INVENTORY_CAPACITY = 3
        const val EXPERIENCE_GAIN = 10
    }
}

interface CounterRepository {
    suspend fun initialize(): CounterSnapshot
    fun observe(): Flow<CounterSnapshot>
    suspend fun increment()
    suspend fun addInventoryItem()
    suspend fun gainExperience()
}

/** This repository is used only by the example feature, so it lives here rather than in domain. */
class RoomCounterRepository(
    private val dao: CounterDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CounterRepository {
    override suspend fun initialize(): CounterSnapshot = withContext(ioDispatcher) {
        dao.insertDefault(ModelCounter())
        dao.select().toDomain()
    }

    override fun observe(): Flow<CounterSnapshot> = dao.observe().map { it.toDomain() }.flowOn(ioDispatcher)

    override suspend fun increment(): Unit = withContext(ioDispatcher) { dao.increment() }
    override suspend fun addInventoryItem(): Unit = withContext(ioDispatcher) {
        dao.addInventoryItem(CounterSnapshot.INVENTORY_CAPACITY)
    }
    override suspend fun gainExperience(): Unit = withContext(ioDispatcher) {
        dao.gainExperience(CounterSnapshot.EXPERIENCE_GAIN)
    }
}

private fun ModelCounterWithInventory.toDomain() = CounterSnapshot(
    count = counter.count,
    itemIds = items.map { it.itemId }.sorted(),
    experience = counter.experience,
)
