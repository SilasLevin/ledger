package com.workbuddy.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workbuddy.ledger.core.datastore.AppPreferences
import com.workbuddy.ledger.core.datastore.SettingsRepository
import com.workbuddy.ledger.core.datastore.ThemeMode
import com.workbuddy.ledger.data.repository.LedgerRepository
import com.workbuddy.ledger.feature.onboarding.OnboardingDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val ledgerRepository: LedgerRepository,
) : ViewModel() {
    val preferences: StateFlow<AppPreferences> = settingsRepository.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppPreferences(),
    )

    fun completeOnboarding(draft: OnboardingDraft) {
        viewModelScope.launch {
            ledgerRepository.initializeLedger(draft)
            settingsRepository.setOnboarded(true)
        }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(themeMode) }
    }
}
