package com.minutesock.template.data.local.model

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "counter")
data class ModelCounter(
    @PrimaryKey val id: Int = 1,
    val count: Int = 0,
    val experience: Int = 0,
)

@Entity(
    tableName = "inventory_item",
    primaryKeys = ["counterId", "itemId"],
    foreignKeys = [ForeignKey(
        entity = ModelCounter::class,
        parentColumns = ["id"],
        childColumns = ["counterId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class ModelInventoryItem(val counterId: Int = 1, val itemId: Int)

data class ModelCounterWithInventory(
    @Embedded val counter: ModelCounter,
    @Relation(parentColumn = "id", entityColumn = "counterId")
    val items: List<ModelInventoryItem>,
)
