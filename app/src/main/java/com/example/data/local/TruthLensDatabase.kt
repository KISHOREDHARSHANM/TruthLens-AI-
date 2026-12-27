package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AnalysisRecord::class],
    version = 1,
    exportSchema = false
)
abstract class TruthLensDatabase : RoomDatabase() {
    abstract fun analysisDao(): AnalysisDao

    companion object {
        @Volatile
        private var instance: TruthLensDatabase? = null

        fun getInstance(context: Context): TruthLensDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TruthLensDatabase::class.java,
                    "truthlens.db"
                ).build().also { instance = it }
            }
        }
    }
}
