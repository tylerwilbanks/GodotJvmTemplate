package com.minutesock.template.data.local.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
data class ModelSettings(
    @PrimaryKey val id: Int = 1,
    val language: String = "English",
    val sfxVolumePercent: Int = 25,
)
