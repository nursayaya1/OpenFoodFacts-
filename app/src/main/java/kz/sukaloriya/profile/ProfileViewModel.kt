package kz.sukaloriya.profile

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
import kz.sukaloriya.diary.data.DiaryRepository
import kz.sukaloriya.home.KCAL_GOAL_RANGE
import kz.sukaloriya.home.Progress
import kz.sukaloriya.settings.CalorieNorm
import kz.sukaloriya.settings.SettingsRepository
import kz.sukaloriya.settings.UserProfile
import kz.sukaloriya.water.WaterRepository
import kz.sukaloriya.weight.WeightEntry
import kz.sukaloriya.weight.WeightRepository
import java.time.LocalDate
import kotlin.math.roundToInt

data class ProfileUiState(
    val isLoading: Boolean = true,
    val profile: UserProfile = UserProfile(),
    val weights: List<WeightEntry> = emptyList(),
    val kcal: Progress = Progress(),
    val water: Progress = Progress(),
) {
    val weightKg: Double? get() = weights.lastOrNull()?.kg

    /** null: норманы есептеуге мәлімет жетпейді. */
    val norm: Int? get() = CalorieNorm.daily(profile, weightKg)?.coerceIn(KCAL_GOAL_RANGE)
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val settings: SettingsRepository,
    private val weight: WeightRepository,
    private val diary: DiaryRepository,
    private val water: WaterRepository,
    today: Flow<LocalDate> = todayFlow(),
) : ViewModel() {

    val state: StateFlow<ProfileUiState> = today.flatMapLatest { date ->
        combine(
            settings.settings,
            weight.history,
            diary.observeDay(date),
            water.observeDay(date),
        ) { settings, weights, entries, drinks ->
            ProfileUiState(
                isLoading = false,
                profile = settings.profile,
                weights = weights,
                kcal = Progress(entries.sumOf { it.kcal }.roundToInt(), settings.calorieGoal),
                water = Progress(drinks.sumOf { it.amountMl }, settings.waterGoalMl),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun saveProfile(profile: UserProfile) {
        viewModelScope.launch { settings.setProfile(profile) }
    }

    fun saveWeight(kg: Double) {
        viewModelScope.launch { weight.save(LocalDate.now(), kg) }
    }

    fun setCalorieGoal(kcal: Int) {
        viewModelScope.launch { settings.setCalorieGoal(kcal) }
    }

    fun setWaterGoal(ml: Int) {
        viewModelScope.launch { settings.setWaterGoal(ml) }
    }
}
