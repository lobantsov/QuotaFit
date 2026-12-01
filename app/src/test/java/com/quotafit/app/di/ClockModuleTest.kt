package com.quotafit.app.di

import org.junit.Assert.assertSame
import org.junit.Test
import kotlin.time.Clock

class ClockModuleTest {
    @Test
    fun `app clock is the system clock`() {
        assertSame(Clock.System, ClockModule.provideClock())
    }
}
