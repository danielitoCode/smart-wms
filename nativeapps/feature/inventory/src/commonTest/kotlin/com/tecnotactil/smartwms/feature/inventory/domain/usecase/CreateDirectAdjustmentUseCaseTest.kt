package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.FakeInventoryRepository
import com.tecnotactil.smartwms.feature.inventory.domain.entity.DirectAdjustmentInput
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryAdjustmentStatus
import com.tecnotactil.smartwms.feature.inventory.domain.entity.InventoryAdjustmentType
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CreateDirectAdjustmentUseCaseTest {

    private fun sample(
        itemId: Int = 42,
        binId: Int = 7,
        warehouseId: Int = 1,
        type: InventoryAdjustmentType = InventoryAdjustmentType.ADD,
        quantity: Int = 3,
        reason: String = "Found stock",
    ) = DirectAdjustmentInput(
        itemId = itemId,
        binId = binId,
        warehouseId = warehouseId,
        type = type,
        quantity = quantity,
        reason = reason,
    )

    @Test
    fun execute_rejectsNonPositiveItemId() = runTest {
        val uc = CreateDirectAdjustmentUseCase(FakeInventoryRepository())
        val ex = assertFailsWith<IllegalArgumentException> {
            uc.execute(sample(itemId = 0))
        }
        assertTrue(ex.message!!.contains("itemId"))
    }

    @Test
    fun execute_rejectsNonPositiveBinId() = runTest {
        val uc = CreateDirectAdjustmentUseCase(FakeInventoryRepository())
        assertFailsWith<IllegalArgumentException> {
            uc.execute(sample(binId = -1))
        }
    }

    @Test
    fun execute_rejectsNonPositiveWarehouseId() = runTest {
        val uc = CreateDirectAdjustmentUseCase(FakeInventoryRepository())
        assertFailsWith<IllegalArgumentException> {
            uc.execute(sample(warehouseId = 0))
        }
    }

    @Test
    fun execute_rejectsNonPositiveQuantity() = runTest {
        val uc = CreateDirectAdjustmentUseCase(FakeInventoryRepository())
        assertFailsWith<IllegalArgumentException> {
            uc.execute(sample(quantity = 0))
        }
    }

    @Test
    fun execute_rejectsQuantityAboveMax() = runTest {
        val uc = CreateDirectAdjustmentUseCase(FakeInventoryRepository())
        assertFailsWith<IllegalArgumentException> {
            uc.execute(sample(quantity = 1_000_001))
        }
    }

    @Test
    fun execute_rejectsBlankReason() = runTest {
        val uc = CreateDirectAdjustmentUseCase(FakeInventoryRepository())
        assertFailsWith<IllegalArgumentException> {
            uc.execute(sample(reason = "   "))
        }
    }

    @Test
    fun execute_trimsReason_andForwardsInput() = runTest {
        val repo = FakeInventoryRepository()
        val uc = CreateDirectAdjustmentUseCase(repo)

        val result = uc.execute(
            sample(
                type = InventoryAdjustmentType.REMOVE,
                quantity = 2,
                reason = "  Damage on floor  ",
            ),
        )

        val sent = repo.lastDirectAdjustment!!
        assertEquals(42, sent.itemId)
        assertEquals(7, sent.binId)
        assertEquals(1, sent.warehouseId)
        assertEquals(InventoryAdjustmentType.REMOVE, sent.type)
        assertEquals(2, sent.quantity)
        assertEquals("Damage on floor", sent.reason)

        assertEquals(55, result.adjustmentId)
        assertEquals(InventoryAdjustmentStatus.APPROVED, result.status)
        assertEquals(3, result.quantityChange)
    }

    @Test
    fun execute_propagatesRepositoryError() = runTest {
        val repo = FakeInventoryRepository().apply {
            directAdjustmentError = IllegalStateException("insufficient stock")
        }
        val uc = CreateDirectAdjustmentUseCase(repo)

        assertFailsWith<IllegalStateException> {
            uc.execute(sample(type = InventoryAdjustmentType.REMOVE))
        }
    }
}
