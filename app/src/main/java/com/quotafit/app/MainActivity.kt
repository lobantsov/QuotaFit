package com.quotafit.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.ui.navigation.AppNavigation
import com.quotafit.app.ui.theme.QuotaFitTheme
import com.quotafit.app.utils.DebugDbInitializer
import org.koin.android.ext.android.inject
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.quotafit.app.widget.WidgetLaunch

class MainActivity : AppCompatActivity() {

    private val appPreferences: AppPreferencesRepository by inject()
    private val debugDbInitializer: DebugDbInitializer by inject()

    /** Screen a home-screen widget asked for (add food, water), opened over the dashboard. */
    private var widgetRoute by mutableStateOf<Any?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetRoute = if (savedInstanceState == null) WidgetLaunch.routeFor(intent?.action, kotlin.time.Clock.System.now().toEpochMilliseconds()) else null
        debugDbInitializer.initialize()
        setContent {
            val themePref by appPreferences.themeFlow.collectAsState(initial = "System")

            QuotaFitTheme(themePreference = themePref) {
                AppNavigation(
                    widgetRoute = widgetRoute,
                    onWidgetRouteOpened = { widgetRoute = null },
                    dataSection = { com.quotafit.app.ui.screens.settings.DataBackupSettings() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        WidgetLaunch.routeFor(intent.action, kotlin.time.Clock.System.now().toEpochMilliseconds())?.let { widgetRoute = it }
    }
}
