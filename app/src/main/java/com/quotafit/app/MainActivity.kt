package com.quotafit.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.ui.navigation.AppNavigation
import com.quotafit.app.ui.theme.QuotaFitTheme
import com.quotafit.app.utils.DebugDbInitializer
import jakarta.inject.Inject
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.quotafit.app.widget.WidgetLaunch
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var appPreferences: AppPreferencesRepository

    @Inject
    lateinit var debugDbInitializer: DebugDbInitializer

    /** Screen a home-screen widget asked for (add food, water), opened over the dashboard. */
    private var widgetRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetRoute = if (savedInstanceState == null) WidgetLaunch.routeFor(intent?.action, kotlin.time.Clock.System.now().toEpochMilliseconds()) else null
        debugDbInitializer.initialize()
        setContent {
            val themePref by appPreferences.themeFlow.collectAsState(initial = "System")

            QuotaFitTheme(themePreference = themePref) {
                AppNavigation(widgetRoute = widgetRoute, onWidgetRouteOpened = { widgetRoute = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        WidgetLaunch.routeFor(intent.action, kotlin.time.Clock.System.now().toEpochMilliseconds())?.let { widgetRoute = it }
    }
}
