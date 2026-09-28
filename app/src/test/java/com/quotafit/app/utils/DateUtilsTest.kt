package com.quotafit.app.utils

import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

class DateUtilsTest {

    @Test
    fun testGetStartOfDay() {
        val date = LocalDate.now()
        val startOfDayTimestamp = DateUtils.getStartOfDay(date)

        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayTimestamp
        }
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
        assertEquals(0, cal.get(Calendar.SECOND))
        assertEquals(0, cal.get(Calendar.MILLISECOND))
    }

    @Test
    fun testToLocalDate() {
        val timestamp = System.currentTimeMillis()
        val localDate = DateUtils.toLocalDate(timestamp)

        val expectedDate = LocalDate.now()
        assertEquals(expectedDate, localDate)
    }
}
