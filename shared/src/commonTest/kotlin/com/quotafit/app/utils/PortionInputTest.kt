package com.quotafit.app.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PortionInputTest {
    @Test
    fun `empty text is allowed while editing`() {
        assertEquals("", PortionInput.accept(""))
        assertNull(PortionInput.parse(""))
        assertFalse(PortionInput.canSave(""))
    }

    @Test
    fun `comma and dot both work`() {
        assertEquals("1,25", PortionInput.accept("1,25"))
        assertEquals("1.25", PortionInput.accept("1.25"))
        assertEquals(1.25, PortionInput.parse("1,25"))
        assertEquals(1.25, PortionInput.parse("1.25"))
        assertEquals(0.5, PortionInput.parse(",5"))
        assertEquals(2.0, PortionInput.parse("2."))
    }

    @Test
    fun `partial numbers are accepted`() {
        assertEquals("2.", PortionInput.accept("2."))
        assertEquals(",", PortionInput.accept(","))
        assertNull(PortionInput.parse(","))
    }

    @Test
    fun `wrong input is rejected`() {
        assertNull(PortionInput.accept("1.234"))
        assertNull(PortionInput.accept("-1"))
        assertNull(PortionInput.accept("1.2.3"))
        assertNull(PortionInput.accept("1,2.3"))
        assertNull(PortionInput.accept("abc"))
        assertNull(PortionInput.accept("1e3"))
    }

    @Test
    fun `upper limit is enforced`() {
        assertEquals("100", PortionInput.accept("100"))
        assertNull(PortionInput.accept("100.01"))
        assertNull(PortionInput.accept("1000"))
    }

    @Test
    fun `zero cannot be saved`() {
        assertEquals(0.0, PortionInput.parse("0"))
        assertFalse(PortionInput.canSave("0"))
        assertFalse(PortionInput.canSave("0,00"))
        assertTrue(PortionInput.canSave("0,01"))
    }

    @Test
    fun `finished text has two decimals`() {
        assertEquals("1.50", PortionInput.format(1.5, '.'))
        assertEquals("1,25", PortionInput.format(1.25, ','))
        assertEquals("0.30", PortionInput.format(0.3, '.'))
    }

    @Test
    fun `servings text keeps two decimals`() {
        assertEquals("1.08", PortionInput.text(1.08, '.'))
        assertEquals("1,08", PortionInput.text(1.08, ','))
        assertEquals("1.1", PortionInput.text(1.1, '.'))
        assertEquals("1", PortionInput.text(1.0, '.'))
        assertEquals("1.08", PortionInput.text(108.00000000000001 / 100, '.'))
    }
}
