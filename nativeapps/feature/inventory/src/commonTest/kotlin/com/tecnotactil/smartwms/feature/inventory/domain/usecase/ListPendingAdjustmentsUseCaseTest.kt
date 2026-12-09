package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.FakeInventoryRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ListPendingAdjustmentsUseCaseTest {

    private val repo = FakeInventoryRepository()
    private val useCase = ListPendingAdjustmentsUseCase(repo)

    @Test
    fun execute_defaultPagination_passesThrough() = runTest {
        repo.pendingResult = FakeInventoryRepository.samplePendingPage()

        val page = useCase.execute()

        assertEquals(1, page.adjustments.size)
        assertEquals(501, page.adjustments[0].adjustmentId)
        assertNull(repo.lastPendingWarehouseId)
        assertEquals(1, repo.lastPendingPage)
        assertEquals(200, repo.lastPendingPerPage)
    }

    @Test
    fun execute_withWarehouseAndPage_passesArgs() = runTest {
        useCase.execute(warehouseId = 3, page = 2, perPage = 50)

        assertEquals(3, repo.lastPendingWarehouseId)
        assertEquals(2, repo.lastPendingPage)
        assertEquals(50, repo.lastPendingPerPage)
    }

    @Test
    fun execute_invalidWarehouse_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(warehouseId = 0)
        }
        assertNull(repo.lastPendingPage)
    }

    @Test
    fun execute_invalidPage_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(page = 0)
        }
    }

    @Test
    fun execute_invalidPerPage_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(perPage = 0)
        }
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(perPage = 1001)
        }
    }
}
