package com.tasbihrun.dhikr.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RunSessionEntity::class,
        SanctuaryItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TasbihDatabase : RoomDatabase() {

    abstract fun tasbihDao(): TasbihDao

    companion object {
        private const val DATABASE_NAME = "tasbih_run_offline.db"

        @Volatile
        private var INSTANCE: TasbihDatabase? = null

        fun getInstance(context: Context): TasbihDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TasbihDatabase::class.java,
                    DATABASE_NAME
                ).build().also { INSTANCE = it }
            }
        }
    }
}
