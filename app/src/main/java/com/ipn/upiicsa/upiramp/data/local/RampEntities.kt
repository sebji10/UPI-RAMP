package com.ipn.upiicsa.upiramp.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.util.UUID

enum class RampStatus(val label: String, val accessibilityDesc: String) {
    BUENO("Buen estado", "Pendiente adecuada y superficie libre de obstáculos"),
    MODERADO("Moderado", "Transitable con precaución; desgaste o inclinación pronunciada"),
    MALO("Malo / Obstruida", "Inaccesible, baches graves o bloqueo físico")
}

enum class SyncStatus {
    SYNCED,
    PENDING
}

@Entity(tableName = "ramps")
data class RampEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val code: String,
    val name: String,
    val buildingRef: String,
    val buildingSide: String,
    val orientation: String,
    val description: String,
    val startLat: Double,
    val startLng: Double,
    val endLat: Double,
    val endLng: Double,
    val status: String,
    val photoUri: String,
    val syncStatus: String = SyncStatus.SYNCED.name,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val centerLat: Double get() = (startLat + endLat) / 2.0
    val centerLng: Double get() = (startLng + endLng) / 2.0
}

@Entity(
    tableName = "ramp_comments",
    foreignKeys = [
        ForeignKey(
            entity = RampEntity::class,
            parentColumns = ["id"],
            childColumns = ["rampId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["rampId"])]
)
data class RampCommentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val rampId: String,
    val authorName: String,
    val commentText: String,
    val reportedStatus: String?,
    val syncStatus: String = SyncStatus.PENDING.name,
    val createdAt: Long = System.currentTimeMillis()
)

data class RampWithComments(
    @Embedded val ramp: RampEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "rampId"
    )
    val comments: List<RampCommentEntity>
)