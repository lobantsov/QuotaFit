package com.quotafit.app.ui.viewmodels.settings

import com.quotafit.shared.resources.*
import org.jetbrains.compose.resources.StringResource

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.samsungimport.SamsungCsvFileReader
import com.quotafit.app.domain.samsungimport.ImportSamsungProductsUseCase
import com.quotafit.app.domain.samsungimport.SamsungImportPreview
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Temporary one-time import of products from a Samsung Health CSV file. */
class SamsungProductsImportViewModel(
    private val useCase: ImportSamsungProductsUseCase,
    private val reader: SamsungCsvFileReader
) : ViewModel() {
    var busy by mutableStateOf(false)
        private set

    /** Products found in the picked file, waiting for the user's confirmation. */
    var pending by mutableStateOf<SamsungImportPreview?>(null)
        private set

    var addedCount by mutableStateOf<Int?>(null)
        private set

    var error by mutableStateOf<StringResource?>(null)
        private set

    fun pickFile(uri: Uri) = launch {
        val preview = useCase.preview(reader.read(uri))
        when {
            preview == null -> error = Res.string.samsung_import_not_samsung
            preview.toAdd.isEmpty() -> error = Res.string.samsung_import_nothing_new
            else -> pending = preview
        }
    }

    fun confirm() {
        val preview = pending ?: return
        pending = null
        launch { addedCount = useCase.import(preview.toAdd) }
    }

    fun cancel() {
        pending = null
    }

    private fun launch(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        addedCount = null
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = Res.string.samsung_import_failed
            } finally {
                busy = false
            }
        }
    }
}
