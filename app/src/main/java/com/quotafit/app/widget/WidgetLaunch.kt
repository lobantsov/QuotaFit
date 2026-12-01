package com.quotafit.app.widget

import android.content.Context
import android.content.Intent
import com.quotafit.app.MainActivity
import com.quotafit.app.ui.navigation.AddFood
import com.quotafit.app.ui.navigation.Water

/** Widget taps that open the app on a specific screen. */
object WidgetLaunch {
    const val ACTION_ADD_FOOD = "com.quotafit.app.action.ADD_FOOD"
    const val ACTION_OPEN_WATER = "com.quotafit.app.action.OPEN_WATER"

    fun addFoodIntent(context: Context): Intent = launchIntent(context, ACTION_ADD_FOOD)

    fun waterIntent(context: Context): Intent = launchIntent(context, ACTION_OPEN_WATER)

    private fun launchIntent(context: Context, action: String): Intent = Intent(context, MainActivity::class.java)
        .setAction(action)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    /** Screen to open over the dashboard for a widget [action], or null when the launch is not from a widget. */
    fun routeFor(action: String?, nowMillis: Long): Any? = when (action) {
        ACTION_ADD_FOOD -> AddFood(date = nowMillis)
        ACTION_OPEN_WATER -> Water
        else -> null
    }
}
