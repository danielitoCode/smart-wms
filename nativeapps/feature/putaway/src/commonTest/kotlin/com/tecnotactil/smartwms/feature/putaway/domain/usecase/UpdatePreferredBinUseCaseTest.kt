package com.tecnotactil.smartwms.feature.putaway.domain.usecase

import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.ConfirmPutawayResult
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PendingPutawayItem
import com.tecnotactil.smartwms.feature.putaway.domain.entity.PutawaySuggestion
import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredInput
import com.tecnotactil.smartwms.feature.putaway.domain.entity.UpdatePreferredResult
import com.tecnotactil.smartwms.feature.putaway.domain.repository.PutawayRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UpdatePreferredBinUseCaseTest {

    private class FakeRepo : PutawayRepository {
        var lastInput: UpdatePreferredInput? = null
        var result = UpdatePreferredResult(
            message = "Preferred bin for SKU-1 set to A-01",
            itemId = 1,
            binId = 4,
            binCode = "A-01",
        )

        override suspend fun listPending(warehouseId: Int): List<PendingPutawayItem> = emptyList()
        override suspend fun suggest(itemId: Int): PutawaySuggestion =
            error("not used")
        override suspend fun confirm(input: ConfirmPutawayInput): ConfirmPutawayResult =
            error("not used")
        override suspend fun updatePreferred(input: UpdatePreferredInput): UpdatePreferredResult {
            lastInput = input
            return result
        }
    }

    @Test
    fun execute_rejectsNonPositiveItemId() = runTest {
        val uc = UpdatePreferredBinUseCase(FakeRepo())
        assertFailsWith<IllegalArgumentException> {
            uc.execute(UpdatePreferredInput(itemId = 0, binId = 4))
        }
    }

    @Test
    fun execute_rejectsNonPositiveBinId() = runTest {
        val uc = UpdatePreferredBinUseCase(FakeRepo())
        assertFailsWith<IllegalArgumentException> {
            uc.execute(UpdatePreferredInput(itemId = 1, binId = -1))
        }
    }

    @Test
    fun execute_forwardsInput_andReturnsResult() = runTest {
        val repo = FakeRepo()
        val uc = UpdatePreferredBinUseCase(repo)
        val out = uc.execute(
            UpdatePreferredInput(itemId = 9, binId = 12, setAsPrimary = true),
        )
        assertEquals(9, repo.lastInput?.itemId)
        assertEquals(12, repo.lastInput?.binId)
        assertEquals(true, repo.lastInput?.setAsPrimary)
        assertEquals("A-01", out.binCode)
        assertEquals(9, out.itemId)
    }
}
