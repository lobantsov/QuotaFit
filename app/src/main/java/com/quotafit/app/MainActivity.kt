package com.quotafit.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import com.quotafit.app.ui.navigation.AppNavigation
import com.quotafit.app.ui.theme.QuotaFitTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            QuotaFitTheme {
                AppNavigation()
            }
        }
    }
}