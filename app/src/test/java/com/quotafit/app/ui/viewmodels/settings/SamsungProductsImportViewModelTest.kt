package com.quotafit.app.ui.viewmodels.settings

import com.quotafit.shared.resources.*

import android.app.Application
import android.net.Uri
import com.quotafit.app.data.samsungimport.SamsungCsvFileReader
import com.quotafit.app.domain.samsungimport.ImportSamsungProductsUseCase
import com.quotafit.app.domain.samsungimport.ImportedProduct
import com.quotafit.app.domain.samsungimport.SamsungImportPreview
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@ExperimentalCoroutinesApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class SamsungProductsImportViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()
    private val useCase = mockk<ImportSamsungProductsUseCase>(relaxed = true)
    private val reader = mockk<SamsungCsvFileReader>()
    private val uri = Uri.parse("content://docs/food.csv")
    private val rice = ImportedProduct("Rice", 130.0, 2.7, 0.3, 28.0)
    private val vm = SamsungProductsImportViewModel(useCase, reader)

    @Test
    fun `file shows preview`() = runTest {
        coEvery { reader.read(uri) } returns "csv"
        coEvery { useCase.preview("csv") } returns SamsungImportPreview(listOf(rice), 4)
        vm.pickFile(uri)
        assertEquals(SamsungImportPreview(listOf(rice), 4), vm.pending)
        assertFalse(vm.busy)
    }

    @Test
    fun `confirm inserts and reports`() = runTest {
        coEvery { reader.read(uri) } returns "csv"
        coEvery { useCase.preview("csv") } returns SamsungImportPreview(listOf(rice), 0)
        coEvery { useCase.import(listOf(rice)) } returns 1
        vm.pickFile(uri)
        vm.confirm()
        coVerify { useCase.import(listOf(rice)) }
        assertNull(vm.pending)
        assertEquals(1, vm.addedCount)
    }

    @Test
    fun `cancel keeps database`() = runTest {
        coEvery { reader.read(uri) } returns "csv"
        coEvery { useCase.preview("csv") } returns SamsungImportPreview(listOf(rice), 0)
        vm.pickFile(uri)
        vm.cancel()
        assertNull(vm.pending)
        coVerify(exactly = 0) { useCase.import(any()) }
    }

    @Test
    fun `foreign file shows error`() = runTest {
        coEvery { reader.read(uri) } returns "csv"
        coEvery { useCase.preview("csv") } returns null
        vm.pickFile(uri)
        assertEquals(Res.string.samsung_import_not_samsung, vm.error)
        assertNull(vm.pending)
    }

    @Test
    fun `nothing new shows error`() = runTest {
        coEvery { reader.read(uri) } returns "csv"
        coEvery { useCase.preview("csv") } returns SamsungImportPreview(emptyList(), 7)
        vm.pickFile(uri)
        assertEquals(Res.string.samsung_import_nothing_new, vm.error)
        assertNull(vm.pending)
    }

    @Test
    fun `read failure shows error`() = runTest {
        coEvery { reader.read(uri) } throws IOException("io")
        vm.pickFile(uri)
        assertEquals(Res.string.samsung_import_failed, vm.error)
        assertFalse(vm.busy)
    }
}
