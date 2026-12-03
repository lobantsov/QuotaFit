package com.quotafit.app.domain.model

import com.quotafit.app.domain.usecase.validateSet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InputBoundsTest {
    @Test
    fun weight_must_be_finite_and_within_bounds() {
        assertTrue(InputBounds.isValidWeight(0.0))
        assertTrue(InputBounds.isValidWeight(InputBounds.MAX_WEIGHT_KG))
        listOf(-0.5, 1000.01, 1e300, Double.NaN, Double.POSITIVE_INFINITY).forEach { assertFalse(InputBounds.isValidWeight(it), "$it") }
    }

    @Test
    fun reps_must_be_between_one_and_the_maximum() {
        assertTrue(InputBounds.isValidReps(1))
        assertTrue(InputBounds.isValidReps(InputBounds.MAX_REPS))
        listOf(0, -1, InputBounds.MAX_REPS + 1).forEach { assertFalse(InputBounds.isValidReps(it), "$it") }
    }

    @Test
    fun logged_sets_use_the_same_bounds() {
        assertNull(validateSet(1000.0, 1000, null, null))
        assertEquals(WorkoutError.INVALID_WEIGHT, validateSet(1000.5, 5, null, null))
        assertEquals(WorkoutError.INVALID_WEIGHT, validateSet(20.0, 5, 1e300, 5))
        assertEquals(WorkoutError.INVALID_REPS, validateSet(20.0, 1001, null, null))
        assertEquals(WorkoutError.INVALID_REPS, validateSet(20.0, 5, 20.0, 5000))
    }
}
