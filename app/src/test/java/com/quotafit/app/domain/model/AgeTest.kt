package com.quotafit.app.domain.model

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class AgeTest {
    @Test
    fun `age grows on the birthday, not before`() {
        val birth = LocalDate(1996, 6, 15)
        assertEquals(29, ageInYears(birth, LocalDate(2026, 6, 14)))
        assertEquals(30, ageInYears(birth, LocalDate(2026, 6, 15)))
        assertEquals(29, ageInYears(birth, LocalDate(2026, 1, 1)))
    }

    @Test
    fun `leap day birthday counts on first of march in other years`() {
        val birth = LocalDate(2000, 2, 29)
        assertEquals(25, ageInYears(birth, LocalDate(2026, 2, 28)))
        assertEquals(26, ageInYears(birth, LocalDate(2026, 3, 1)))
    }
}
