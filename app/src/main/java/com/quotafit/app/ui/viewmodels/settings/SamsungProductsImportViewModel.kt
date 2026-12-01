package com.quotafit.app.ui.viewmodels.settings

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.R
import com.quotafit.app.data.samsungimport.SamsungCsvFileReader
import com.quotafit.app.domain.samsungimport.ImportSamsungProductsUseCase
import com.quotafit.app.domain.samsungimport.SamsungImportPreview
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Temporary one-time import of products from a Samsung Health CSV file. */
@HiltViewModel
class SamsungProductsImportViewModel @Inject constructor(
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

    @get:StringRes
    var error by mutableStateOf<Int?>(null)
        private set

    fun pickFile(uri: Uri) = launch {
        val preview = useCase.preview(reader.read(uri))
        when {
            preview == null -> error = R.string.samsung_import_not_samsung
            preview.toAdd.isEmpty() -> error = R.string.samsung_import_nothing_new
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
                error = R.string.samsung_import_failed
            } finally {
                busy = false
            }
        }
    }
}
