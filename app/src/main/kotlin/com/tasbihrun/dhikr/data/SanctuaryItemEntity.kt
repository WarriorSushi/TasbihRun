package com.tasbihrun.dhikr.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.tasbihrun.dhikr.domain.PlantedSanctuaryItem
import com.tasbihrun.dhikr.domain.RunMode
import com.tasbihrun.dhikr.domain.SanctuaryItemType

@Entity(tableName = "sanctuary_items")
data class SanctuaryItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val itemTypeId: String,
    val slotIndex: Int,
    val plantedEpochMillis: Long,
    val sourceRunModeId: String
) {
    fun toDomain(): PlantedSanctuaryItem = PlantedSanctuaryItem(
        id = id,
        itemType = SanctuaryItemType.fromId(itemTypeId),
        slotIndex = slotIndex,
        plantedEpochMillis = plantedEpochMillis,
        sourceRunMode = RunMode.fromId(sourceRunModeId)
    )
}
