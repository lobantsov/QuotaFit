package com.quotafit.app.di

import com.quotafit.app.MainActivity
import com.quotafit.app.QuotaFitApplication
import org.junit.Assert.assertEquals
import org.junit.Test

/** Dependencies come from Koin only; Hilt's generated base classes must be gone. */
class NoHiltTest {
    @Test
    fun applicationAndActivityAreNotHiltGenerated() {
        assertEquals(android.app.Application::class.java, QuotaFitApplication::class.java.superclass)
        assertEquals(androidx.appcompat.app.AppCompatActivity::class.java, MainActivity::class.java.superclass)
    }

    @Test
    fun hiltIsNotOnTheClasspath() {
        val found = runCatching { Class.forName("dagger.hilt.android.HiltAndroidApp") }.isSuccess
        assertEquals(false, found)
    }
}
