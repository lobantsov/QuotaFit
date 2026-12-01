package com.quotafit.app.widget

import com.quotafit.app.domain.model.NutritionTargets
import com.quotafit.app.ui.viewmodels.food.NutritionAmounts
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class NutritionWidgetMapperTest {
    private val uk = Locale.forLanguageTag("uk-UA")
    private val targets = NutritionTargets(calories = 2000, protein = 150.0, fats = 66.66, carbs = 200.0)

    @Test
    fun formatsKcalAsWholeAndMacrosWithOneDecimal() {
        val model = NutritionWidgetMapper.map(NutritionAmounts(1234.5, 12.34, 7.06, 180.0), targets, uk)

        assertEquals(WidgetValue("1235", "2000", 1234.5f / 2000f), model.calories)
        assertEquals("12,3", model.protein.consumed)
        assertEquals("150,0", model.protein.goal)
        assertEquals("7,1", model.fat.consumed)
        assertEquals("66,7", model.fat.goal)
        assertEquals("180,0", model.carbs.consumed)
    }

    @Test
    fun usesDotForEnglishLocale() {
        val model = NutritionWidgetMapper.map(NutritionAmounts(proteins = 12.34), targets, Locale.US)

        assertEquals("12.3", model.protein.consumed)
    }

    @Test
    fun emptyDayShowsZeros() {
        val model = NutritionWidgetMapper.map(NutritionAmounts(), targets, uk)

        assertEquals(WidgetValue("0", "2000", 0f), model.calories)
        assertEquals(WidgetValue("0,0", "150,0", 0f), model.protein)
    }

    @Test
    fun progressIsCappedAtFullBar() {
        val model = NutritionWidgetMapper.map(NutritionAmounts(calories = 3500.0, proteins = 75.0), targets, uk)

        assertEquals(1f, model.calories.progress)
        assertEquals(0.5f, model.protein.progress)
    }

    @Test
    fun zeroGoalGivesEmptyBar() {
        val model = NutritionWidgetMapper.map(NutritionAmounts(fats = 10.0),
            targets.copy(fats = 0.0), uk)

        assertEquals(0f, model.fat.progress)
        assertEquals("0,0", model.fat.goal)
    }

    @Test
    fun invalidValuesDoNotBreakTheBar() {
        assertEquals(0f, NutritionWidgetMapper.progress(Double.NaN, 100.0))
        assertEquals(0f, NutritionWidgetMapper.progress(-5.0, 100.0))
        assertEquals(0f, NutritionWidgetMapper.progress(5.0, Double.POSITIVE_INFINITY))
    }
}
