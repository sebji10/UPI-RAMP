package com.ipn.upiicsa.upiramp.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RampDao {

    @Transaction
    @Query("SELECT * FROM ramps ORDER BY code ASC")
    fun observeAllRamps(): Flow<List<RampWithComments>>

    @Transaction
    @Query("SELECT * FROM ramps WHERE status = :status ORDER BY code ASC")
    fun observeRampsByStatus(status: String): Flow<List<RampWithComments>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRamp(ramp: RampEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRamps(ramps: List<RampEntity>)

    @Delete
    suspend fun deleteRamp(ramp: RampEntity)

    @Delete
    suspend fun deleteComment(comment: RampCommentEntity)

    @Query("UPDATE ramps SET status = :newStatus, syncStatus = :syncStatus, updatedAt = :timestamp WHERE id = :rampId")
    suspend fun updateRampStatus(
        rampId: String,
        newStatus: String,
        syncStatus: String = SyncStatus.PENDING.name,
        timestamp: Long = System.currentTimeMillis()
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: RampCommentEntity)

    @Query("SELECT * FROM ramps WHERE syncStatus = 'PENDING'")
    suspend fun getPendingRamps(): List<RampEntity>

    @Query("SELECT * FROM ramp_comments WHERE syncStatus = 'PENDING'")
    suspend fun getPendingComments(): List<RampCommentEntity>

    @Query("UPDATE ramps SET syncStatus = 'SYNCED' WHERE id = :rampId")
    suspend fun markRampAsSynced(rampId: String)

    @Query("UPDATE ramp_comments SET syncStatus = 'SYNCED' WHERE id = :commentId")
    suspend fun markCommentAsSynced(commentId: String)
}