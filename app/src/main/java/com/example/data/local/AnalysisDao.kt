package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AnalysisDao {
    @Query("SELECT * FROM analysis_records ORDER BY analyzedAt DESC")
    fun observeAll(): Flow<List<AnalysisRecord>>

    @Query("SELECT * FROM analysis_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AnalysisRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: AnalysisRecord): Long

    @Query("DELETE FROM analysis_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM analysis_records")
    suspend fun deleteAll()
}
