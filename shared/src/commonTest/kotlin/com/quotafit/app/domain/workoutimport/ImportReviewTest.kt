package com.quotafit.app.domain.workoutimport

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ImportReviewTest {
    @Test
    fun missing_or_bad_values_cannot_be_saved() {
        listOf(ImportedSet(null, 8), ImportedSet(20.0, null), ImportedSet(20.0, 8, rightInvalid = true)).forEach {
            assertEquals(SetIssue.INVALID, ImportReview.issue(it))
            assertNull(ImportReview.plannedSet(it))
        }
    }

    @Test
    fun unusual_values_are_pointed_out_but_allowed() {
        assertEquals(SetIssue.SUSPICIOUS, ImportReview.issue(ImportedSet(350.0, 5)))
        assertEquals(SetIssue.SUSPICIOUS, ImportReview.issue(ImportedSet(20.0, 8, 20.0, 80)))
        assertEquals(PlannedSet(350.0, 5), ImportReview.plannedSet(ImportedSet(350.0, 5)))
    }

    @Test
    fun usual_values_have_no_issue() {
        assertNull(ImportReview.issue(ImportedSet(300.0, 50, warmup = true)))
        assertEquals(PlannedSet(12.5, 10, 15.0, 9, warmup = true), ImportReview.plannedSet(ImportedSet(12.5, 10, 15.0, 9, warmup = true)))
    }
}
