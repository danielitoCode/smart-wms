package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.FakeInventoryRepository
import com.tecnotactil.smartwms.feature.inventory.domain.entity.BinLookup
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class LookupBinUseCaseTest {

    private val repo = FakeInventoryRepository()
    private val useCase = LookupBinUseCase(repo)

    @Test
    fun execute_trimsAndPassesToRepository() = runTest {
        repo.binLookupResult = BinLookup(
            binId = 7,
            warehouseId = 1,
            binCode = "A-01-01",
            binBarcode = "BIN-A0101",
        )

        val result = useCase.execute("  A-01-01  ")

        assertEquals(7, result.binId)
        assertEquals("A-01-01", result.binCode)
        assertEquals("A-01-01", repo.lastBinLookupCode)
    }

    @Test
    fun execute_blank_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute("   ")
        }
        assertNull(repo.lastBinLookupCode)
    }

    @Test
    fun execute_tooLong_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute("x".repeat(129))
        }
        assertNull(repo.lastBinLookupCode)
    }
}
