package com.quotafit.app.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.components.QuotaFitCard
import com.quotafit.app.ui.components.QuotaOutlinedButton
import com.quotafit.app.ui.viewmodels.settings.DataBackupViewModel

/** Settings block that saves all data to a file and restores it, wired to the system file picker. */
@Composable
fun DataBackupSettings(viewModel: DataBackupViewModel = hiltViewModel()) {
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ZIP_MIME)) { uri ->
        uri?.let(viewModel::export)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::requestImport)
    }
    DataBackupSection(
        busy = viewModel.busy,
        message = viewModel.message,
        onExport = { exportLauncher.launch(viewModel.suggestedFileName()) },
        onImport = { importLauncher.launch(IMPORT_MIME_TYPES) }
        // , showSamsungImport = true
    )
    if (viewModel.pendingImport != null) {
        ImportConfirmDialog(onConfirm = viewModel::confirmImport, onDismiss = viewModel::cancelImport)
    }
}

@Composable
fun DataBackupSection(busy: Boolean, @StringRes message: Int?, onExport: () -> Unit, onImport: () -> Unit
    /* , showSamsungImport: Boolean = false */) {
    Column {
        Text(
            text = stringResource(R.string.backup_section_title),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        QuotaFitCard {
            Text(
                text = stringResource(R.string.backup_section_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            QuotaOutlinedButton(stringResource(R.string.backup_export), onExport, enabled = !busy,
                icon = Icons.Outlined.FileDownload)
            Spacer(Modifier.height(8.dp))
            QuotaOutlinedButton(stringResource(R.string.backup_import), onImport, enabled = !busy,
                icon = Icons.Outlined.FileUpload)
            // One-time Samsung Health products import (SamsungProductsImport.kt), hidden after use.
            // if (showSamsungImport) {
            //     Spacer(Modifier.height(8.dp))
            //     SamsungProductsImport()
            // }
            if (busy) {
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.backup_working), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (message != null) {
                Text(
                    text = stringResource(message),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (message == R.string.backup_export_done) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
    }
}

@Composable
fun ImportConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_import_confirm_title)) },
        text = { Text(stringResource(R.string.backup_import_confirm_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.backup_import_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

private const val ZIP_MIME = "application/zip"
private val IMPORT_MIME_TYPES = arrayOf(ZIP_MIME, "application/x-zip-compressed", "application/octet-stream")
