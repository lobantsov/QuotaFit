package com.quotafit.app.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetLaunchTest {
    @Test
    fun waterActionOpensWaterScreen() {
        assertEquals("water_main", WidgetLaunch.routeFor(WidgetLaunch.ACTION_OPEN_WATER, nowMillis = 5L))
    }

    @Test
    fun addFoodActionOpensAddFoodForToday() {
        assertEquals("add_food?date=5", WidgetLaunch.routeFor(WidgetLaunch.ACTION_ADD_FOOD, nowMillis = 5L))
    }

    @Test
    fun otherActionsOpenNothing() {
        assertNull(WidgetLaunch.routeFor("android.intent.action.MAIN", nowMillis = 5L))
        assertNull(WidgetLaunch.routeFor(null, nowMillis = 5L))
    }
}
