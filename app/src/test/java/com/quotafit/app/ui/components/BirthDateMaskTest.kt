package com.quotafit.app.ui.components

import androidx.compose.ui.text.AnnotatedString
import com.quotafit.app.utils.InputValues
import org.junit.Assert.*
import org.junit.Test

class BirthDateMaskTest {
    @Test
    fun `typing digits inserts separators and deleting stays editable`() {
        val input = listOf("", "1", "15", "150", "1506", "15062", "15062000")
        val expected = listOf("", "1", "15", "15.0", "15.06", "15.06.2", "15.06.2000")
        assertEquals(expected, input.map(::formatBirthDateDigits))
        assertEquals(expected.reversed(), input.reversed().map(::formatBirthDateDigits))
    }

    @Test
    fun `paste accepts formatted dates strips other characters and limits length`() {
        assertEquals("15062000", birthDateDigits("15.06.2000"))
        assertEquals("15.06.2000", formatBirthDateDigits("15.06.2000"))
        assertEquals("15.06.2000", formatBirthDateDigits("1506200099abc"))
        assertEquals("", formatBirthDateDigits("abc"))
        assertNull(InputValues.birthDate(formatBirthDateDigits("31022000")))
        assertNotNull(InputValues.birthDate(formatBirthDateDigits("29022000")))
    }

    @Test
    fun `cursor positions map safely in both directions for every input length`() {
        for (length in 0..8) {
            val original = "15062000".take(length)
            val transformed = BirthDateMask.filter(AnnotatedString(original))
            assertEquals(formatBirthDateDigits(original), transformed.text.text)
            val offsets = transformed.offsetMapping
            for (position in 0..length) {
                val mapped = offsets.originalToTransformed(position)
                assertTrue(mapped in 0..transformed.text.length)
                assertEquals(position, offsets.transformedToOriginal(mapped))
            }
            for (position in 0..transformed.text.length) {
                assertTrue(offsets.transformedToOriginal(position) in 0..length)
            }
        }
    }
}
