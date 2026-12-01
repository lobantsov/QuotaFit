package com.quotafit.app.data.backup

import android.app.Application
import android.net.Uri
import com.quotafit.app.domain.repository.FileRef
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class FileRefsTest {
    @Test
    fun uriSurvivesTheRoundTrip() {
        val uri = Uri.parse("content://com.android.providers/document/backup%20file.zip")
        assertEquals(FileRef(uri.toString()), uri.toFileRef())
        assertEquals(uri, uri.toFileRef().toUri())
    }
}
