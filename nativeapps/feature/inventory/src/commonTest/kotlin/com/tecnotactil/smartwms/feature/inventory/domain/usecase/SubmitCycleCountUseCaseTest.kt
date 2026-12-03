package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.FakeInventoryRepository
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountStatus
import com.tecnotactil.smartwms.feature.inventory.domain.entity.CycleCountSubmitLine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SubmitCycleCountUseCaseTest {

    private val repo = FakeInventoryRepository()
    private val useCase = SubmitCycleCountUseCase(repo)

    @Test
    fun execute_happyPath_submitsExpectedLines() = runTest {
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(status = CycleCountStatus.PENDING)

        val lines = listOf(
            CycleCountSubmitLine.Expected(countLineId = 100, countedQuantity = 9),
        )
        val result = useCase.execute(10, lines)

        assertEquals(10, repo.lastSubmitCountId)
        assertEquals(lines, repo.lastSubmitLines)
        assertEquals(repo.submitResult, result)
        assertEquals(10, repo.lastGetCycleCountId)
    }

    @Test
    fun execute_rejectsCompletedStatus() = runTest {
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail(status = CycleCountStatus.COMPLETED)

        val error = assertFailsWith<IllegalArgumentException> {
            useCase.execute(
                10,
                listOf(CycleCountSubmitLine.Expected(100, 5)),
            )
        }
        assertTrue(error.message!!.contains("COMPLETED"))
        assertEquals(null, repo.lastSubmitCountId)
    }

    @Test
    fun execute_rejectsEmptyLines() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(10, emptyList())
        }
    }

    @Test
    fun execute_rejectsDuplicateCountLineIds() = runTest {
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail()

        assertFailsWith<IllegalArgumentException> {
            useCase.execute(
                10,
                listOf(
                    CycleCountSubmitLine.Expected(100, 1),
                    CycleCountSubmitLine.Expected(100, 2),
                ),
            )
        }
    }

    @Test
    fun execute_rejectsUnexpectedItemAlreadyInSnapshot() = runTest {
        repo.cycleCountDetail = FakeInventoryRepository.sampleDetail()

        assertFailsWith<IllegalArgumentException> {
            useCase.execute(
                10,
                listOf(
                    CycleCountSubmitLine.Expected(100, 1),
                    CycleCountSubmitLine.Unexpected(itemId = 42, countedQuantity = 1),
                ),
            )
        }
    }

    @Test
    fun execute_rejectsOutOfRangeQuantity() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(
                10,
                listOf(CycleCountSubmitLine.Expected(100, -1)),
            )
        }
    }
}
