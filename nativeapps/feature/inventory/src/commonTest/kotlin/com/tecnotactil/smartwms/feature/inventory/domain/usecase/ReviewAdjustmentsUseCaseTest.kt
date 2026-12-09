package com.tecnotactil.smartwms.feature.inventory.domain.usecase

import com.tecnotactil.smartwms.feature.inventory.domain.FakeInventoryRepository
import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewAction
import com.tecnotactil.smartwms.feature.inventory.domain.entity.AdjustmentReviewDecision
import com.tecnotactil.smartwms.feature.inventory.domain.entity.ReviewAdjustmentsResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ReviewAdjustmentsUseCaseTest {

    private val repo = FakeInventoryRepository()
    private val useCase = ReviewAdjustmentsUseCase(repo)

    @Test
    fun execute_approve_passesNormalizedDecision() = runTest {
        repo.reviewResult = ReviewAdjustmentsResult(approved = 1, rejected = 0)

        val result = useCase.execute(
            listOf(
                AdjustmentReviewDecision(
                    adjustmentId = 501,
                    action = AdjustmentReviewAction.APPROVE,
                    rejectionReason = "ignored",
                ),
            ),
        )

        assertEquals(1, result.approved)
        assertEquals(0, result.rejected)
        val sent = repo.lastReviewDecisions!!
        assertEquals(1, sent.size)
        assertEquals(501, sent[0].adjustmentId)
        assertEquals(AdjustmentReviewAction.APPROVE, sent[0].action)
        assertNull(sent[0].rejectionReason)
    }

    @Test
    fun execute_reject_trimsReason() = runTest {
        repo.reviewResult = ReviewAdjustmentsResult(approved = 0, rejected = 1)

        useCase.execute(
            listOf(
                AdjustmentReviewDecision(
                    adjustmentId = 502,
                    action = AdjustmentReviewAction.REJECT,
                    rejectionReason = "  damaged  ",
                ),
            ),
        )

        assertEquals("damaged", repo.lastReviewDecisions!![0].rejectionReason)
    }

    @Test
    fun execute_empty_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(emptyList())
        }
        assertNull(repo.lastReviewDecisions)
    }

    @Test
    fun execute_duplicateIds_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(
                listOf(
                    AdjustmentReviewDecision(501, AdjustmentReviewAction.APPROVE),
                    AdjustmentReviewDecision(501, AdjustmentReviewAction.REJECT, "x"),
                ),
            )
        }
    }

    @Test
    fun execute_invalidId_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(
                listOf(AdjustmentReviewDecision(0, AdjustmentReviewAction.APPROVE)),
            )
        }
    }

    @Test
    fun execute_rejectWithoutReason_throws() = runTest {
        assertFailsWith<IllegalArgumentException> {
            useCase.execute(
                listOf(
                    AdjustmentReviewDecision(
                        adjustmentId = 503,
                        action = AdjustmentReviewAction.REJECT,
                        rejectionReason = "   ",
                    ),
                ),
            )
        }
        assertNull(repo.lastReviewDecisions)
    }
}
