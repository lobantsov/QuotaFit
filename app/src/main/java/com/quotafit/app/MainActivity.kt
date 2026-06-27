package com.quotafit.app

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
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var appPreferences: AppPreferencesRepository

    @Inject
    lateinit var debugDbInitializer: DebugDbInitializer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        debugDbInitializer.initialize()
        setContent {
            val themePref by appPreferences.themeFlow.collectAsState(initial = "System")

            QuotaFitTheme(themePreference = themePref) {
                AppNavigation()
            }
        }
    }
}