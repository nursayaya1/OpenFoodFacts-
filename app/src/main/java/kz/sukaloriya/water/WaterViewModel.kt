package kz.sukaloriya.water

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.sukaloriya.core.todayFlow
import kz.sukaloriya.settings.Settings
import kz.sukaloriya.settings.SettingsRepository
import kz.sukaloriya.water.reminder.ReminderScheduler
import java.time.LocalDate

data class WaterUiState(
    val entries: List<WaterEntry> = emptyList(),
    val settings: Settings = Settings(),
) {
    val totalMl: Int get() = entries.sumOf { it.amountMl }
    val progress: Float get() = (totalMl.toFloat() / settings.waterGoalMl).coerceIn(0f, 1f)

    /** Мақсаттан асса, 100%-дан көп болады. */
    val percent: Int get() = totalMl * 100 / settings.waterGoalMl
}

@OptIn(ExperimentalCoroutinesApi::class)
class WaterViewModel(
    private val water: WaterRepository,
    private val settings: SettingsRepository,
    private val scheduler: ReminderScheduler,
    today: Flow<LocalDate> = todayFlow(),
) : ViewModel() {

    /** Су жазбалары мен баптауды бір UI күйіне біріктіреді. */
    val state: StateFlow<WaterUiState> = combine(
        today.flatMapLatest { water.observeDay(it) },
        settings.settings,
        ::WaterUiState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WaterUiState())

    fun add(amountMl: Int) {
        viewModelScope.launch { water.add(LocalDate.now(), amountMl) }
    }

    fun reduce(amountMl: Int) {
        viewModelScope.launch { water.reduce(LocalDate.now(), amountMl) }
    }

    fun setGoal(ml: Int) {
        viewModelScope.launch { settings.setWaterGoal(ml) }
    }

    fun setReminder(enabled: Boolean, intervalHours: Int) {
        viewModelScope.launch {
            settings.setReminder(enabled, intervalHours)
            if (enabled) scheduler.schedule(intervalHours) else scheduler.cancel()
        }
    }

    fun testReminder() = scheduler.showNow()
}
