package com.tecnotactil.smartwms.infrastructure.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OutboxDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: OutboxEntity): Long

    @Update
    suspend fun update(entity: OutboxEntity)

    @Query(
        """
        SELECT * FROM outbox
        WHERE status IN ('PENDING', 'FAILED')
        ORDER BY createdAtMs ASC
        LIMIT :limit
        """,
    )
    suspend fun listReady(limit: Int = 50): List<OutboxEntity>

    @Query("SELECT * FROM outbox WHERE id = :id")
    suspend fun getById(id: Long): OutboxEntity?

    @Query(
        """
        SELECT * FROM outbox
        WHERE status != 'DONE'
        ORDER BY createdAtMs DESC
        """,
    )
    fun observePending(): Flow<List<OutboxEntity>>

    @Query("SELECT COUNT(*) FROM outbox WHERE status IN ('PENDING', 'FAILED', 'IN_FLIGHT')")
    fun observePendingCount(): Flow<Int>

    @Query("DELETE FROM outbox WHERE status = 'DONE' AND updatedAtMs < :beforeMs")
    suspend fun purgeDone(beforeMs: Long): Int
}
