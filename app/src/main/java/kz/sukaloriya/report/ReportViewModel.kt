package kz.sukaloriya.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kz.sukaloriya.core.todayFlow
import kz.sukaloriya.diary.data.DayNutrition
import kz.sukaloriya.diary.data.DiaryRepository
import kz.sukaloriya.settings.SettingsRepository
import kz.sukaloriya.water.WaterRepository
import java.time.LocalDate

data class ReportDay(val date: LocalDate, val food: DayNutrition, val waterMl: Int)

data class ReportUiState(
    val days: List<ReportDay> = emptyList(),
    val selectedDate: LocalDate? = null,
    val kcalGoal: Int = 0,
    val waterGoalMl: Int = 0,
) {
    /** Күн таңдалмаса немесе аптадан шығып кетсе, бүгінгі күн алынады. */
    val selected: ReportDay? get() = days.find { it.date == selectedDate } ?: days.lastOrNull()
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModel(
    private val diary: DiaryRepository,
    private val water: WaterRepository,
    private val settings: SettingsRepository,
    today: Flow<LocalDate> = todayFlow(),
) : ViewModel() {

    private val selectedDate = MutableStateFlow<LocalDate?>(null)

    val state: StateFlow<ReportUiState> = today.flatMapLatest { date ->
        combine(
            diary.observeWeek(date),
            water.observeWeek(date),
            settings.settings,
            selectedDate,
        ) { food, waterByDay, goals, selected ->
            ReportUiState(
                days = food.map { day ->
                    val dayDate = LocalDate.ofEpochDay(day.epochDay)
                    ReportDay(dayDate, day, waterByDay[dayDate] ?: 0)
                },
                selectedDate = selected,
                kcalGoal = goals.calorieGoal,
                waterGoalMl = goals.waterGoalMl,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportUiState())

    fun select(date: LocalDate) {
        selectedDate.value = date
    }
}
