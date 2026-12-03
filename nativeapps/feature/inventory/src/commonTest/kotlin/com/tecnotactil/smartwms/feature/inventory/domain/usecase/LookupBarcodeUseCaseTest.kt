package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.FakeInventoryRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LookupBarcodeUseCaseTest {

    private val repo = FakeInventoryRepository()
    private val useCase = LookupBarcodeUseCase(repo)

    @Test
    fun execute_trimsBarcode_and_delegatesToRepository() = runTest {
        val expected = FakeInventoryRepository.sampleLookup(itemId = 99, sku = "TRIMMED")
        repo.lookupResult = expected

        val result = useCase.execute("  ABC-123  ")

        assertEquals("ABC-123", repo.lastLookupBarcode)
        assertEquals(expected, result)
        assertEquals(99, result.itemId)
        assertEquals("TRIMMED", result.sku)
        assertEquals(1, result.locations.size)
    }

    @Test
    fun execute_rejectsBlankBarcode() = runTest {
        val error = assertFailsWith<IllegalArgumentException> {
            useCase.execute("   ")
        }
        assertTrue(error.message!!.contains("required", ignoreCase = true))
        assertEquals(null, repo.lastLookupBarcode)
    }

    @Test
    fun execute_rejectsEmptyBarcode() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute("")
        }
        assertEquals(null, repo.lastLookupBarcode)
    }

    @Test
    fun execute_rejectsBarcodeLongerThan128() = runTest {
        val tooLong = "x".repeat(129)
        val error = assertFailsWith<IllegalArgumentException> {
            useCase.execute(tooLong)
        }
        assertTrue(error.message!!.contains("128"))
        assertEquals(null, repo.lastLookupBarcode)
    }

    @Test
    fun execute_acceptsBarcodeOfLength128() = runTest {
        val max = "y".repeat(128)
        repo.lookupResult = FakeInventoryRepository.sampleLookup()

        useCase.execute(max)

        assertEquals(max, repo.lastLookupBarcode)
    }

    @Test
    fun execute_propagatesRepositoryFailure() = runTest {
        repo.lookupError = RuntimeException("network down")

        val error = assertFailsWith<RuntimeException> {
            useCase.execute("SKU-1")
        }
        assertEquals("network down", error.message)
        assertEquals("SKU-1", repo.lastLookupBarcode)
    }
}
