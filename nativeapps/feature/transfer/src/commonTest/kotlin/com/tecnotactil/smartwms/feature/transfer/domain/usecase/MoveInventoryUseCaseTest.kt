package com.tecnotactil.smartwms.feature.transfer.domain.usecase

import com.tecnotactil.smartwms.feature.transfer.domain.FakeTransferRepository
import com.tecnotactil.smartwms.feature.transfer.domain.entity.BinTransferInput
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class MoveInventoryUseCaseTest {

    private val repo = FakeTransferRepository()
    private val useCase = MoveInventoryUseCase(repo)

    @Test
    fun execute_validInput_passesNormalizedToRepository() = runTest {
        repo.result = FakeTransferRepository.sampleResult(transferId = 55, quantityMoved = 2)

        val result = useCase.execute(
            BinTransferInput(
                itemId = 42,
                fromBinId = 7,
                toBinId = 9,
                quantity = 2,
                reason = "  restock  ",
                lotNumber = "  LOT-1  ",
            ),
        )

        assertEquals(55, result.transferId)
        assertEquals(2, result.quantityMoved)
        assertEquals(42, repo.lastInput?.itemId)
        assertEquals(7, repo.lastInput?.fromBinId)
        assertEquals(9, repo.lastInput?.toBinId)
        assertEquals(2, repo.lastInput?.quantity)
        assertEquals("restock", repo.lastInput?.reason)
        assertEquals("LOT-1", repo.lastInput?.lotNumber)
    }

    @Test
    fun execute_blankOptionalFields_becomeNull() = runTest {
        useCase.execute(
            FakeTransferRepository.sampleInput(
                reason = "   ",
                lotNumber = "",
            ),
        )

        assertNull(repo.lastInput?.reason)
        assertNull(repo.lastInput?.lotNumber)
    }

    @Test
    fun execute_sameBins_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(
                FakeTransferRepository.sampleInput(fromBinId = 5, toBinId = 5),
            )
        }
        assertNull(repo.lastInput)
    }

    @Test
    fun execute_invalidIds_throw() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(FakeTransferRepository.sampleInput(itemId = 0))
        }
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(FakeTransferRepository.sampleInput(fromBinId = 0))
        }
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(FakeTransferRepository.sampleInput(toBinId = -1))
        }
        assertNull(repo.lastInput)
    }

    @Test
    fun execute_invalidQuantity_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(FakeTransferRepository.sampleInput(quantity = 0))
        }
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(FakeTransferRepository.sampleInput(quantity = 100_001))
        }
        assertNull(repo.lastInput)
    }

    @Test
    fun execute_reasonTooLong_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(
                FakeTransferRepository.sampleInput(reason = "x".repeat(501)),
            )
        }
        assertNull(repo.lastInput)
    }

    @Test
    fun execute_lotTooLong_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(
                FakeTransferRepository.sampleInput(lotNumber = "L".repeat(101)),
            )
        }
        assertNull(repo.lastInput)
    }
}
