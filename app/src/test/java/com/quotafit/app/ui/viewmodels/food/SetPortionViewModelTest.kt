package com.quotafit.app.ui.viewmodels.food

import androidx.lifecycle.SavedStateHandle
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SetPortionViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private fun vm(weight: String? = null) = SetPortionViewModel(
        mockk<ProductRepository>(relaxed = true),
        SavedStateHandle(buildMap { put("productId", 1L); weight?.let { put("weight", it) } }),
        separator = '.'
    )

    @Test
    fun `typed text is kept as typed`() {
        val vm = vm()
        vm.onTextChanged("")
        assertEquals("", vm.servingsInputText)
        assertEquals(1.0, vm.servings, 0.0)
        assertFalse(vm.canSave)
        vm.onTextChanged("1")
        vm.onTextChanged("1,")
        vm.onTextChanged("1,2")
        vm.onTextChanged("1,25")
        assertEquals("1,25", vm.servingsInputText)
        assertEquals(1.25, vm.servings, 0.0)
        assertTrue(vm.canSave)
    }

    @Test
    fun `invalid edit keeps the previous text`() {
        val vm = vm()
        vm.onTextChanged("2.5")
        vm.onTextChanged("2.555")
        vm.onTextChanged("-2")
        vm.onTextChanged("500")
        assertEquals("2.5", vm.servingsInputText)
        assertEquals(2.5, vm.servings, 0.0)
    }

    @Test
    fun `finishing input formats two decimals`() {
        val vm = vm()
        vm.onTextChanged("1,5")
        vm.onInputFinished()
        assertEquals("1.50", vm.servingsInputText)
    }

    @Test
    fun `finishing empty input restores the value`() {
        val vm = vm("150")
        vm.onTextChanged("")
        vm.onInputFinished()
        assertEquals("1.50", vm.servingsInputText)
        assertEquals(1.5, vm.servings, 0.0)
    }

    @Test
    fun `ruler sets value and text`() {
        val vm = vm()
        vm.onSliderChanged(0.3)
        assertEquals(0.3, vm.servings, 0.0)
        assertEquals("0.30", vm.servingsInputText)
    }

    @Test
    fun `zero cannot be saved`() {
        val vm = vm()
        vm.onTextChanged("0")
        assertFalse(vm.canSave)
    }

    @Test
    fun `typed two decimals stay exact`() {
        val vm = vm()
        vm.onTextChanged("1.08")
        vm.onInputFinished()
        assertEquals(1.08, vm.servings, 0.0)
        assertEquals("1.08", vm.servingsInputText)
    }

    @Test
    fun `reopened portion keeps two decimals`() {
        val vm = vm((1.08 * 100.0).toString())
        assertEquals(1.08, vm.servings, 0.0)
        assertEquals("1.08", vm.servingsInputText)
    }
}
