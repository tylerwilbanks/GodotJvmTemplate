package com.minutesock.template.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.minutesock.template.data.local.model.ModelCounter
import com.minutesock.template.data.local.model.ModelCounterWithInventory
import com.minutesock.template.data.local.model.ModelInventoryItem
import kotlinx.coroutines.flow.Flow

@Dao
abstract class CounterDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertDefault(counter: ModelCounter)

    @Transaction
    @Query("SELECT * FROM counter WHERE id = 1")
    abstract suspend fun select(): ModelCounterWithInventory

    @Transaction
    @Query("SELECT * FROM counter WHERE id = 1")
    abstract fun observe(): Flow<ModelCounterWithInventory>

    @Query("UPDATE counter SET count = count + 1 WHERE id = 1")
    abstract suspend fun increment()

    @Query("UPDATE counter SET experience = experience + :points WHERE id = 1")
    abstract suspend fun gainExperience(points: Int)

    @Insert
    abstract suspend fun insertItem(item: ModelInventoryItem)

    @Transaction
    open suspend fun addInventoryItem(capacity: Int) {
        val current = select()
        if (current.items.size >= capacity) return
        insertItem(ModelInventoryItem(itemId = (current.items.maxOfOrNull { it.itemId } ?: 0) + 1))
    }
}
