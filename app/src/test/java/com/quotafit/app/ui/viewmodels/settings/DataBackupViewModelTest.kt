package com.quotafit.app.ui.viewmodels.settings

import com.quotafit.shared.resources.*

import android.app.Application
import android.net.Uri
import com.quotafit.app.data.backup.BackupError
import com.quotafit.app.data.backup.BackupException
import com.quotafit.app.domain.repository.AppRestarter
import com.quotafit.app.domain.repository.DataBackupRepository
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import kotlinx.datetime.LocalDate

@ExperimentalCoroutinesApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class DataBackupViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()
    private val repository = mockk<DataBackupRepository>(relaxed = true)
    private val restarter = mockk<AppRestarter>(relaxed = true)
    private val uri = Uri.parse("content://docs/backup.zip")
    private val file = com.quotafit.app.domain.repository.FileRef("content://docs/backup.zip")
    private val vm = DataBackupViewModel(repository, restarter)

    @Test
    fun `file name contains date`() {
        assertEquals("quotafit-backup-2026-12-01.zip", vm.suggestedFileName(LocalDate(2026, 12, 1)))
    }

    @Test
    fun `export reports success`() = runTest {
        vm.export(uri)
        coVerify { repository.exportTo(file) }
        assertEquals(Res.string.backup_export_done, vm.message)
        assertFalse(vm.busy)
    }

    @Test
    fun `export reports failure`() = runTest {
        coEvery { repository.exportTo(file) } throws IOException("disk")
        vm.export(uri)
        assertEquals(Res.string.backup_export_failed, vm.message)
        assertFalse(vm.busy)
    }

    @Test
    fun `import waits for confirmation`() = runTest {
        vm.requestImport(uri)
        assertEquals(uri, vm.pendingImport)
        coVerify(exactly = 0) { repository.importFrom(any()) }
        vm.cancelImport()
        assertNull(vm.pendingImport)
        coVerify(exactly = 0) { repository.importFrom(any()) }
    }

    @Test
    fun `confirmed import restarts`() = runTest {
        vm.requestImport(uri)
        vm.confirmImport()
        coVerifyOrder { repository.importFrom(file); restarter.restart() }
        assertNull(vm.pendingImport)
    }

    @Test
    fun `import error is explained`() = runTest {
        coEvery { repository.importFrom(file) } throws BackupException(BackupError.NEWER_VERSION)
        vm.requestImport(uri)
        vm.confirmImport()
        assertEquals(Res.string.backup_error_newer, vm.message)
        verify(exactly = 0) { restarter.restart() }
        assertFalse(vm.busy)
    }
}
