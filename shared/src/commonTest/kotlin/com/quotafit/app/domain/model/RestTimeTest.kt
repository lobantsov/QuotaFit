package com.quotafit.app.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RestTimeTest {
    @Test
    fun readsSecondsOrMinutesWithSeconds() {
        assertEquals(90, RestTime.parse("90"))
        assertEquals(90, RestTime.parse(" 1:30 "))
        assertEquals(120, RestTime.parse("2:00"))
        assertEquals(0, RestTime.parse("0"))
        assertEquals(RestTime.MAX_SECONDS, RestTime.parse("60:00"))
    }

    @Test
    fun refusesAnythingElse() {
        listOf("", "abc", "-5", "1:75", "1:5", "3601", "61:00", "1.5", "1:30:00", "99999999999999").forEach {
            assertNull(RestTime.parse(it), it)
        }
    }

    @Test
    fun showsMinutesAndSeconds() {
        assertEquals("1:30", RestTime.format(90))
        assertEquals("0:45", RestTime.format(45))
        assertEquals("2:00", RestTime.format(120))
        assertEquals("60:00", RestTime.format(3600))
    }

    @Test
    fun boundsAreTheSameForEveryWayIn() {
        assertTrue(RestTime.isValid(0))
        assertTrue(RestTime.isValid(RestTime.MAX_SECONDS))
        assertFalse(RestTime.isValid(-1))
        assertFalse(RestTime.isValid(RestTime.MAX_SECONDS + 1))
    }
}
