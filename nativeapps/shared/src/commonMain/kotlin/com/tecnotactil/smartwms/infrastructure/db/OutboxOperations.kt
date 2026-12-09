package com.tecnotactil.smartwms.infrastructure.db

/**
 * Stable operation keys stored in [OutboxEntity.operation].
 * Sync worker maps these to API paths — do not rename lightly.
 */
object OutboxFeature {
    const val PICKING = "picking"
    const val RECEIVING = "receiving"
    const val PUTAWAY = "putaway"
    const val PACKING = "packing"
    const val SHIPPING = "shipping"
    const val INVENTORY = "inventory"
    const val TRANSFER = "transfer"
}

object OutboxOperation {
    const val CONFIRM_PICK = "confirm_pick"
    const val SHORT_PICK = "short_pick"
    const val COMPLETE_BATCH = "complete_batch"
    const val RECEIVE = "receive"
    const val CONFIRM_PUTAWAY = "confirm_putaway"
    const val UPDATE_PREFERRED = "update_preferred"
    const val VERIFY_PACK = "verify_pack"
    const val COMPLETE_PACK = "complete_pack"
    const val FULFILL_SHIPMENT = "fulfill_shipment"
    const val SUBMIT_CYCLE_COUNT = "submit_cycle_count"
    const val CREATE_DIRECT_ADJUSTMENT = "create_direct_adjustment"
    const val MOVE_BIN = "move_bin"
}
