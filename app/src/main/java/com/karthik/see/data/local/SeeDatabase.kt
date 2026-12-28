package com.karthik.see.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AnalysisEntity::class],
    version = 1,
    exportSchema = true
)
abstract class SeeDatabase : RoomDatabase() {
    abstract fun analysisDao(): AnalysisDao

    companion object {
        @Volatile
        private var INSTANCE: SeeDatabase? = null

        fun getInstance(context: Context): SeeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SeeDatabase::class.java,
                    "see_private_history.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
