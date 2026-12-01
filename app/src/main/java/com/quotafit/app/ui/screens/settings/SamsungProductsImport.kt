package com.quotafit.app.ui.screens.settings

import org.jetbrains.compose.resources.StringResource

import com.quotafit.shared.resources.*

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.quotafit.app.ui.components.QuotaOutlinedButton
import com.quotafit.app.ui.viewmodels.settings.SamsungProductsImportViewModel

/** Temporary button for a one-time import of products from a Samsung Health CSV file. */
@Composable
fun SamsungProductsImport(viewModel: SamsungProductsImportViewModel = koinViewModel()) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::pickFile)
    }
    SamsungProductsImportButton(
        busy = viewModel.busy,
        addedCount = viewModel.addedCount,
        error = viewModel.error,
        onPick = { launcher.launch(CSV_MIME_TYPES) }
    )
    viewModel.pending?.let { preview ->
        SamsungImportConfirmDialog(preview.toAdd.size, preview.skipped, viewModel::confirm, viewModel::cancel)
    }
}

@Composable
fun SamsungProductsImportButton(busy: Boolean, addedCount: Int?, error: StringResource?, onPick: () -> Unit) {
    Column {
        QuotaOutlinedButton(stringResource(Res.string.samsung_import_button), onPick, enabled = !busy,
            icon = Icons.Outlined.PostAdd)
        val text = when {
            error != null -> stringResource(error)
            addedCount != null -> stringResource(Res.string.samsung_import_done, addedCount)
            else -> null
        }
        if (text != null) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun SamsungImportConfirmDialog(toAdd: Int, skipped: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.samsung_import_confirm_title)) },
        text = { Text(stringResource(Res.string.samsung_import_confirm_text, toAdd, skipped)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.samsung_import_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } }
    )
}

private val CSV_MIME_TYPES = arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/octet-stream")
