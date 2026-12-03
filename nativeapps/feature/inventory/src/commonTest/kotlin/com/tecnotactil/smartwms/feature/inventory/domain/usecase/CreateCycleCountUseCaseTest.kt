package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.FakeInventoryRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CreateCycleCountUseCaseTest {

    private val repo = FakeInventoryRepository()
    private val useCase = CreateCycleCountUseCase(repo)

    @Test
    fun execute_delegatesToRepository() = runTest {
        val result = useCase.execute(warehouseId = 3, binIds = listOf(7, 8))

        assertEquals(3, repo.lastCreateWarehouseId)
        assertEquals(listOf(7, 8), repo.lastCreateBinIds)
        assertEquals(repo.createResult, result)
    }

    @Test
    fun execute_rejectsNonPositiveWarehouseId() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(warehouseId = 0, binIds = listOf(1))
        }
        assertEquals(null, repo.lastCreateWarehouseId)
    }

    @Test
    fun execute_rejectsEmptyBinIds() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(warehouseId = 1, binIds = emptyList())
        }
    }

    @Test
    fun execute_rejectsDuplicateBinIds() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(warehouseId = 1, binIds = listOf(5, 5))
        }
    }

    @Test
    fun execute_rejectsNonPositiveBinId() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(warehouseId = 1, binIds = listOf(1, -2))
        }
    }
}
