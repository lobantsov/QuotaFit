package com.quotafit.app.ui.screens

import kotlinx.coroutines.runBlocking

import org.jetbrains.compose.resources.StringResource

import com.quotafit.shared.resources.*

import android.app.Application
import android.graphics.Bitmap
import java.io.File
import org.robolectric.annotation.GraphicsMode
import com.quotafit.app.ui.theme.QuotaFitTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.ui.screens.dashboard.DashboardScreen
import com.quotafit.app.ui.screens.food.AddFoodScreen
import com.quotafit.app.ui.screens.food.FoodDetailScreen
import com.quotafit.app.ui.screens.target.EditTargetScreen
import com.quotafit.app.ui.viewmodels.dashboard.DashboardViewModel
import com.quotafit.app.ui.viewmodels.food.*
import com.quotafit.app.ui.viewmodels.target.EditTargetViewModel
import com.quotafit.app.ui.viewmodels.weight.WeightViewModel
import io.mockk.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import com.quotafit.app.utils.DateUtils
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], application = Application::class, qualifiers = "uk-rUA-w360dp-h800dp")
class NutritionDesignScreensTest {
    @get:Rule val compose = createComposeRule()
    private fun text(id: StringResource, vararg args: Any) = runBlocking { org.jetbrains.compose.resources.getString(id, *args) }
    private fun export(name: String) {
        compose.runOnIdle {
            val activity = androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(androidx.test.runner.lifecycle.Stage.RESUMED).first()
            val view = activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            val folder = File("build/reports/nutrition-design")
            folder.mkdirs()
            File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    private val group = MealGroupUiItem("one", "14:30", 580.4, 68.25, 14.04, 46.0, "Chicken, rice", listOf(5))

    @Test
    fun `diary card opens existing meal and add button preserves selected date`() {
        val vm = mockk<FoodDetailViewModel>(relaxed = true)
        val date = DateUtils.today().minus(1, DateTimeUnit.DAY)
        every { vm.selectedDate } returns MutableStateFlow(date)
        every { vm.dailyNutritionSummary } returns MutableStateFlow(DailyNutritionSummary(consumedCalories = 1449.6, consumedProtein = 95.44, consumedFats = 48.0, consumedCarbs = 160.05, targetCalories = 2100, targetProtein = 158.0, targetFats = 70.0, targetCarbs = 210.0))
        every { vm.mealGroupsUiList } returns MutableStateFlow(listOf(group))
        every { vm.deleteError } returns null
        var edited: List<Long> = emptyList()
        var addedDate = -1L
        compose.setContent { QuotaFitTheme(themePreference = "Light") {
            FoodDetailScreen({}, {}, { addedDate = it }, { _, _, _ -> }, { _, _, ids -> edited = ids }, {}, vm)
        } }
        export("food_diary")
        compose.onNodeWithText("1450").assertIsDisplayed()
        compose.onNodeWithText("95,4 / 158,0 г").assertIsDisplayed()
        compose.onNodeWithText("580").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Б: 46,0г").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Ж: 14,0г").assertIsDisplayed()
        compose.onNodeWithText("В: 68,3г").assertIsDisplayed()
        compose.onNodeWithText(text(Res.string.design_add_meal_record)).assertIsDisplayed().performClick()
        assertEquals(DateUtils.getStartOfDay(date), addedDate)
        compose.onNodeWithText("14:30").performScrollTo().performClick()
        assertEquals(listOf(5L), edited)
        compose.onNodeWithText("14:30").performTouchInput { swipeLeft() }
        coVerify(exactly = 0) { vm.deleteMealGroups(any()) }
        compose.onNodeWithContentDescription(text(Res.string.action_delete)).performClick()
        compose.onNodeWithText(text(Res.string.delete_record_confirmation)).assertIsDisplayed()
        compose.onNodeWithText(text(Res.string.action_cancel)).performClick()
        coVerify(exactly = 0) { vm.deleteMealGroups(any()) }
        compose.onNodeWithTag("nutrition_week").performScrollTo().performTouchInput { swipeRight() }
        compose.waitForIdle()
        val previousMonday = DateUtils.startOfWeek(date).minus(7, DateTimeUnit.DAY)
        compose.onNodeWithText(previousMonday.day.toString()).performClick()
        verify { vm.setSelectedDate(previousMonday) }

    }

    @Test
    fun `catalog product opens portion editor and new product action stays available`() {
        val vm = mockk<AddFoodViewModel>(relaxed = true)
        every { vm.filteredProducts } returns MutableStateFlow(listOf(ProductEntity(7, "Куряче філе (грудка)", 110.0, 23.1, 1.2, 0.0)))
        every { vm.availableDishes } returns MutableStateFlow(emptyList())
        val selectedProducts = MutableStateFlow(mapOf(7L to 1.5))
        every { vm.selectedProducts } returns selectedProducts
        val existingIds = androidx.compose.runtime.mutableStateOf(emptySet<Long>())
        val ingredientMode = androidx.compose.runtime.mutableStateOf(false)
        var savedIngredients = false
        every { vm.searchQuery } returns MutableStateFlow("")
        every { vm.productSelection } returns com.quotafit.app.ui.selection.MultiSelection()
        every { vm.dishSelection } returns com.quotafit.app.ui.selection.MultiSelection()
        every { vm.productDeleteError } returns null
        every { vm.preferredMealTime } returns MutableStateFlow(null)
        val portions = mockk<LogDishPortionViewModel>(relaxed = true)
        every { portions.saveSuccess } returns MutableSharedFlow()
        var selected = -1L
        var created = false
        compose.setContent { QuotaFitTheme(themePreference = "Light") {
            AddFoodScreen({}, { created = true }, { selected = it }, {}, {}, {}, vm, portions, existingIngredientIds = existingIds.value,
                isIngredientSelection = ingredientMode.value, onSaveIngredients = { savedIngredients = true })
        } }
        export("add_food")
        compose.onNodeWithText("Куряче філе (грудка)").assertIsDisplayed().performClick()
        assertEquals(7L, selected)
        compose.onNodeWithText(text(Res.string.design_new_product)).performClick()
        assertTrue(created)
        compose.onNodeWithText(text(Res.string.btn_next)).assertIsDisplayed()
        compose.runOnIdle {
            selected = -1L
            selectedProducts.value = emptyMap()
            existingIds.value = setOf(7L)
        }
        compose.onNodeWithText(text(Res.string.ingredient_already_added)).assertIsDisplayed()
        compose.onNode(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.ToggleableState)).assertIsOn().assertIsNotEnabled()
        compose.onNodeWithText("Куряче філе (грудка)").performClick()
        assertEquals(-1L, selected)
        assertFalse(savedIngredients)
        compose.runOnIdle { ingredientMode.value = true }
        compose.onNodeWithText(text(Res.string.action_save)).assertIsDisplayed().performClick()
        assertTrue(savedIngredients)
    }

    @Test
    fun `goal screen stepper invokes bounded change and save action`() {
        val vm = mockk<EditTargetViewModel>(relaxed = true)
        every { vm.calories } returns "2100"
        every { vm.protein } returns "158"
        every { vm.fats } returns "70"
        every { vm.carbs } returns "210"
        every { vm.ready } returns true
        every { vm.saving } returns false
        every { vm.error } returns null
        compose.setContent { QuotaFitTheme(themePreference = "Light") { EditTargetScreen({}, vm) } }
        export("edit_target")
        compose.onNodeWithText(text(Res.string.design_default_meal_time)).assertDoesNotExist()
        val plus = text(Res.string.design_increase, text(Res.string.design_calories))
        compose.onNodeWithContentDescription(plus).performScrollTo().performClick()
        verify { vm.step("calories", 50) }
        compose.onNodeWithText(text(Res.string.design_save_goals)).performClick()
        verify { vm.save(any()) }
    }

    @Test
    fun `dashboard combined nutrition card opens displayed date without meal shortcuts`() {
        val vm = mockk<DashboardViewModel>(relaxed = true)
        val date = DateUtils.today().minus(1, DateTimeUnit.DAY)
        every { vm.selectedDate } returns MutableStateFlow(date)
        every { vm.consumedCalories } returns MutableStateFlow(1449.6)
        every { vm.targetCalories } returns MutableStateFlow(2100)
        every { vm.consumedProtein } returns MutableStateFlow(95.44)
        every { vm.consumedFats } returns MutableStateFlow(48.0)
        every { vm.consumedCarbs } returns MutableStateFlow(160.05)
        every { vm.targetProtein } returns MutableStateFlow(158.0)
        every { vm.targetFats } returns MutableStateFlow(70.0)
        every { vm.targetCarbs } returns MutableStateFlow(210.0)
        every { vm.recentMeals } returns MutableStateFlow(listOf(group))
        every { vm.consumedWater } returns MutableStateFlow(250)
        every { vm.targetWater } returns MutableStateFlow(2000)
        every { vm.currentQuickWaterAmount } returns MutableStateFlow(250)
        val weights = mockk<WeightViewModel>()
        every { weights.history } returns MutableStateFlow(emptyList())
        every { weights.profileWeight } returns MutableStateFlow(80.0)
        var openedDate = -1L
        compose.setContent { QuotaFitTheme(themePreference = "Light") {
            DashboardScreen({}, { openedDate = it }, {}, {}, vm, weights)
        } }
        export("dashboard")
        compose.onNodeWithContentDescription(text(Res.string.design_previous_day)).assertDoesNotExist()
        compose.onNodeWithText(text(Res.string.design_day_calories)).assertIsDisplayed().performClick()
        val timestamp = DateUtils.getStartOfDay(date)
        assertEquals(timestamp, openedDate)
        compose.onNodeWithText(text(Res.string.design_quick_actions)).assertDoesNotExist()
        compose.onNodeWithText(text(Res.string.design_recent_meals)).assertDoesNotExist()
        compose.onNodeWithText("1450").assertIsDisplayed()
        compose.onNodeWithText("95,4").assertIsDisplayed()
        compose.onNodeWithText("/ 158,0").assertIsDisplayed()
        compose.onNodeWithText("160,1").assertIsDisplayed()
    }

    @Test
    fun `water button swipes volume`() {
        val vm = mockk<DashboardViewModel>(relaxed = true)
        every { vm.selectedDate } returns MutableStateFlow(DateUtils.today())
        every { vm.consumedCalories } returns MutableStateFlow(0.0)
        every { vm.targetCalories } returns MutableStateFlow(2000)
        every { vm.consumedProtein } returns MutableStateFlow(0.0)
        every { vm.consumedFats } returns MutableStateFlow(0.0)
        every { vm.consumedCarbs } returns MutableStateFlow(0.0)
        every { vm.targetProtein } returns MutableStateFlow(100.0)
        every { vm.targetFats } returns MutableStateFlow(60.0)
        every { vm.targetCarbs } returns MutableStateFlow(200.0)
        every { vm.consumedWater } returns MutableStateFlow(0)
        every { vm.targetWater } returns MutableStateFlow(2000)
        every { vm.currentQuickWaterAmount } returns MutableStateFlow(500)
        val weights = mockk<WeightViewModel>()
        every { weights.history } returns MutableStateFlow(emptyList())
        every { weights.profileWeight } returns MutableStateFlow(80.0)
        compose.setContent { QuotaFitTheme(themePreference = "Light") {
            DashboardScreen({}, {}, {}, {}, vm, weights)
        } }
        val label = text(Res.string.water_quick_add_description, 500)
        val button = compose.onNodeWithContentDescription(label)
        button.performTouchInput {
            down(center)
            repeat(10) { moveBy(androidx.compose.ui.geometry.Offset(0f, -40f)) }
            up()
        }
        verify(exactly = 1) { vm.cycleWaterAmount(1) }
        verify(exactly = 0) { vm.cycleWaterAmount(-1) }
        button.performTouchInput {
            down(center)
            repeat(10) { moveBy(androidx.compose.ui.geometry.Offset(0f, 40f)) }
            up()
        }
        verify(exactly = 1) { vm.cycleWaterAmount(-1) }
        button.performTouchInput { swipeUp() }
        verify(exactly = 2) { vm.cycleWaterAmount(1) }
        verify(exactly = 0) { vm.quickAddWater() }
        button.performClick()
        verify(exactly = 1) { vm.quickAddWater() }
    }
}
