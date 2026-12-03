package com.workbuddy.ledger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workbuddy.ledger.core.ui.LedgerApp
import com.workbuddy.ledger.core.ui.theme.LedgerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            LedgerTheme(themeMode = preferences.themeMode) {
                LedgerApp(
                    onboarded = preferences.onboarded,
                    themeMode = preferences.themeMode,
                    onCompleteOnboarding = viewModel::completeOnboarding,
                    onThemeModeChange = viewModel::setThemeMode,
                )
            }
        }
    }
}
