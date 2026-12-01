package com.quotafit.app.ui.viewmodels.settings

import com.quotafit.shared.resources.*
import org.jetbrains.compose.resources.StringResource

import android.net.Uri
import com.quotafit.app.data.backup.toFileRef
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.backup.BackupError
import com.quotafit.app.data.backup.BackupException
import com.quotafit.app.domain.repository.AppRestarter
import com.quotafit.app.domain.repository.DataBackupRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.quotafit.app.utils.DateUtils
import kotlinx.datetime.LocalDate

class DataBackupViewModel(
    private val repository: DataBackupRepository,
    private val restarter: AppRestarter
) : ViewModel() {
    var busy by mutableStateOf(false)
        private set

    /** Result of the last action, shown under the buttons. */
    var message by mutableStateOf<StringResource?>(null)
        private set

    /** File chosen for import that still waits for the user's confirmation. */
    var pendingImport by mutableStateOf<Uri?>(null)
        private set

    fun suggestedFileName(today: LocalDate = DateUtils.today()) = "quotafit-backup-$today.zip"

    fun export(target: Uri) = launchAction(Res.string.backup_export_failed) {
        repository.exportTo(target.toFileRef())
        message = Res.string.backup_export_done
    }

    fun requestImport(source: Uri) {
        if (busy) return
        message = null
        pendingImport = source
    }

    fun cancelImport() {
        pendingImport = null
    }

    fun confirmImport() {
        val source = pendingImport ?: return
        pendingImport = null
        launchAction(Res.string.backup_import_failed) {
            repository.importFrom(source.toFileRef())
            restarter.restart()
        }
    }

    private fun launchAction(failure: StringResource, action: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupException) {
                message = when (e.error) {
                    BackupError.NOT_A_BACKUP -> Res.string.backup_error_not_backup
                    BackupError.NEWER_VERSION -> Res.string.backup_error_newer
                    BackupError.TOO_OLD -> Res.string.backup_error_too_old
                    BackupError.CORRUPTED -> Res.string.backup_error_corrupted
                }
            } catch (_: Exception) {
                message = failure
            } finally {
                busy = false
            }
        }
    }
}
