package com.ipn.upiicsa.upiramp.data.repository

import com.ipn.upiicsa.upiramp.data.local.RampCommentEntity
import com.ipn.upiicsa.upiramp.data.local.RampDao
import com.ipn.upiicsa.upiramp.data.local.RampEntity
import com.ipn.upiicsa.upiramp.data.local.RampStatus
import com.ipn.upiicsa.upiramp.data.local.RampWithComments
import com.ipn.upiicsa.upiramp.data.local.SyncStatus
import com.ipn.upiicsa.upiramp.data.preferences.UserPreferences
import kotlinx.coroutines.flow.Flow

class RampRepository(
    private val rampDao: RampDao
) {
    fun observeRamps(filterStatus: String): Flow<List<RampWithComments>> {
        return if (filterStatus == UserPreferences.FILTER_ALL) {
            rampDao.observeAllRamps()
        } else {
            rampDao.observeRampsByStatus(filterStatus)
        }
    }

    suspend fun addCommentAndOptionalStatus(
        rampId: String,
        authorName: String,
        commentText: String,
        newStatus: RampStatus?
    ) {
        val cleanAuthor = authorName.trim().ifEmpty { "Estudiante UPIICSA" }
        val comment = RampCommentEntity(
            rampId = rampId,
            authorName = cleanAuthor,
            commentText = commentText.trim(),
            reportedStatus = newStatus?.name,
            syncStatus = SyncStatus.PENDING.name,
            createdAt = System.currentTimeMillis()
        )
        rampDao.insertComment(comment)

        if (newStatus != null) {
            rampDao.updateRampStatus(
                rampId = rampId,
                newStatus = newStatus.name,
                syncStatus = SyncStatus.PENDING.name
            )
        }
    }

    suspend fun insertNewRamp(ramp: RampEntity) {
        rampDao.insertRamp(ramp)
    }

    suspend fun deleteRamp(ramp: RampEntity) {
        rampDao.deleteRamp(ramp)
    }

    suspend fun deleteComment(comment: RampCommentEntity) {
        rampDao.deleteComment(comment)
    }
}