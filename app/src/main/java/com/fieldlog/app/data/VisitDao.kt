package com.fieldlog.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitDao {
    @Insert suspend fun insert(visit: VisitEntity)

    @Query("SELECT * FROM visits WHERE createdAt >= :start AND createdAt < :end ORDER BY createdAt DESC, id DESC")
    fun observeDay(start: Long, end: Long): Flow<List<VisitEntity>>

    @Query("SELECT COUNT(*) FROM visits WHERE syncStatus = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM visits WHERE syncStatus = 'PENDING' ORDER BY createdAt, id")
    suspend fun pending(): List<VisitEntity>

    @Query("UPDATE visits SET syncStatus = 'SYNCED' WHERE id = :id AND syncStatus = 'PENDING'")
    suspend fun markSynced(id: String)

    @Query("SELECT * FROM visits WHERE id = :id")
    suspend fun find(id: String): VisitEntity?
}
