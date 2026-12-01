package com.quotafit.app.widget

import com.quotafit.app.ui.navigation.AddFood
import com.quotafit.app.ui.navigation.Water
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetLaunchTest {
    @Test
    fun waterActionOpensWaterScreen() {
        assertEquals(Water, WidgetLaunch.routeFor(WidgetLaunch.ACTION_OPEN_WATER, nowMillis = 5L))
    }

    @Test
    fun addFoodActionOpensAddFoodForToday() {
        assertEquals(AddFood(date = 5L), WidgetLaunch.routeFor(WidgetLaunch.ACTION_ADD_FOOD, nowMillis = 5L))
    }

    @Test
    fun otherActionsOpenNothing() {
        assertNull(WidgetLaunch.routeFor("android.intent.action.MAIN", nowMillis = 5L))
        assertNull(WidgetLaunch.routeFor(null, nowMillis = 5L))
    }
}
