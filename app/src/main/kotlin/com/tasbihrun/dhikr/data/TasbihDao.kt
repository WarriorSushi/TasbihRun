package com.tasbihrun.dhikr.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TasbihDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRunSession(entity: RunSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSanctuaryItem(entity: SanctuaryItemEntity): Long

    @Query("SELECT * FROM run_sessions ORDER BY completedEpochMillis DESC")
    fun observeAllRunSessions(): Flow<List<RunSessionEntity>>

    @Query("SELECT * FROM sanctuary_items ORDER BY slotIndex ASC, id ASC")
    fun observeSanctuaryItems(): Flow<List<SanctuaryItemEntity>>

    @Query("SELECT COALESCE(MAX(slotIndex), -1) FROM sanctuary_items")
    suspend fun getMaxSanctuarySlotIndex(): Int

    @Query("SELECT COUNT(*) FROM sanctuary_items")
    suspend fun getSanctuaryItemCount(): Int

    @Query("DELETE FROM sanctuary_items WHERE slotIndex = :slotIndex")
    suspend fun deleteSanctuaryItemAtSlot(slotIndex: Int)

    @Query("DELETE FROM sanctuary_items WHERE slotIndex IN (:slotIndices)")
    suspend fun deleteSanctuaryItemsAtSlots(slotIndices: List<Int>)
}
