package com.quotafit.app.data.samsungimport

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/** Reads the CSV file the user picked in the system file picker as UTF-8 text. */
class SamsungCsvFileReader @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun read(uri: Uri): String = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open $uri")
        input.use { stream ->
            val bytes = stream.readBytes()
            if (bytes.size > MAX_BYTES) throw IOException("File too large")
            bytes.toString(Charsets.UTF_8)
        }
    }

    private companion object {
        const val MAX_BYTES = 5 * 1024 * 1024
    }
}
