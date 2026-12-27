package com.tasbihrun.dhikr.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "run_sessions",
    indices = [Index(value = ["epochDay"])]
)
data class RunSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val modeId: String,
    val totalAdhkar: Int,
    val durationSeconds: Int,
    val phraseBreakdownJson: String,
    val completedEpochMillis: Long,
    val epochDay: Long,
    val plantedItemId: String?
)
