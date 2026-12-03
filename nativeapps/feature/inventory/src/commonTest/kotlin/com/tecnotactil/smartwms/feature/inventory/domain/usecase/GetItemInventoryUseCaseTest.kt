package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.FakeInventoryRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GetItemInventoryUseCaseTest {

    private val repo = FakeInventoryRepository()
    private val useCase = GetItemInventoryUseCase(repo)

    @Test
    fun execute_passesItemIdAndQueryToRepository() = runTest {
        val page = FakeInventoryRepository.samplePage(itemId = 15, total = 3)
        repo.itemInventoryResult = page

        val result = useCase.execute(
            itemId = 15,
            warehouseId = 2,
            page = 2,
            perPage = 25,
        )

        assertEquals(15, repo.lastGetItemId)
        assertEquals(15, repo.lastGetParams?.itemId)
        assertEquals(2, repo.lastGetParams?.warehouseId)
        assertEquals(2, repo.lastGetParams?.page)
        assertEquals(25, repo.lastGetParams?.perPage)
        assertEquals(page, result)
        assertEquals(3, result.total)
    }

    @Test
    fun execute_usesDefaultPaginationWhenOmitted() = runTest {
        repo.itemInventoryResult = FakeInventoryRepository.samplePage()

        useCase.execute(itemId = 1)

        assertEquals(1, repo.lastGetParams?.page)
        assertEquals(50, repo.lastGetParams?.perPage)
        assertEquals(null, repo.lastGetParams?.warehouseId)
    }

    @Test
    fun execute_rejectsNonPositiveItemId() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(itemId = 0)
        }
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(itemId = -5)
        }
        assertEquals(null, repo.lastGetItemId)
    }

    @Test
    fun execute_rejectsPageLessThanOne() = runTest {
        val error = assertFailsWith<IllegalArgumentException> {
            useCase.execute(itemId = 1, page = 0)
        }
        assertTrue(error.message!!.contains("page", ignoreCase = true))
        assertEquals(null, repo.lastGetItemId)
    }

    @Test
    fun execute_rejectsPerPageOutOfRange() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(itemId = 1, perPage = 0)
        }
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(itemId = 1, perPage = 501)
        }
        assertEquals(null, repo.lastGetItemId)
    }

    @Test
    fun execute_acceptsBoundaryPerPage() = runTest {
        repo.itemInventoryResult = FakeInventoryRepository.samplePage()

        useCase.execute(itemId = 1, perPage = 1)
        assertEquals(1, repo.lastGetParams?.perPage)

        useCase.execute(itemId = 1, perPage = 500)
        assertEquals(500, repo.lastGetParams?.perPage)
    }

    @Test
    fun execute_propagatesRepositoryFailure() = runTest {
        repo.itemInventoryError = IllegalStateException("forbidden")

        val error = assertFailsWith<IllegalStateException> {
            useCase.execute(itemId = 10)
        }
        assertEquals("forbidden", error.message)
        assertEquals(10, repo.lastGetItemId)
    }
}
