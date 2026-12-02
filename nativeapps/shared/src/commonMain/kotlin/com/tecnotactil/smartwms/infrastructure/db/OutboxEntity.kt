package com.tecnotactil.smartwms.infrastructure.db

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * Durable queue of floor mutations that must reach the backend.
 * Features never talk to Room; they enqueue via [OutboxRepository].
 *
 * Payload is feature-owned JSON (ConfirmPick, ReceiveGoods, etc.).
 * Sync is drained by infrastructure/workers, not by UI screens.
 */
@Entity(
    tableName = "outbox",
    indices = [
        Index(value = ["status", "createdAtMs"]),
        Index(value = ["feature", "status"]),
    ],
)
data class OutboxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** receiving | putaway | picking | packing | shipping */
    val feature: String,
    /** confirm_pick | short_pick | receive | cancel_receipt | ... */
    val operation: String,
    /** JSON body prepared by the feature for the matching API call. */
    val payloadJson: String,
    val warehouseId: Int?,
    /** PENDING | IN_FLIGHT | FAILED | DONE */
    val status: String = OutboxStatus.PENDING,
    val attempts: Int = 0,
    val lastError: String? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

object OutboxStatus {
    const val PENDING = "PENDING"
    const val IN_FLIGHT = "IN_FLIGHT"
    const val FAILED = "FAILED"
    const val DONE = "DONE"
}
