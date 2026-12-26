package kz.sukaloriya.home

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
import kz.sukaloriya.diary.data.Meal
import kz.sukaloriya.settings.SettingsRepository
import kz.sukaloriya.water.WaterRepository
import java.time.LocalDate
import kotlin.math.roundToInt

/** Бір көрсеткіш: қазіргі мән және мақсат. */
data class Progress(val value: Int = 0, val goal: Int = 0) {
    val left: Int get() = goal - value
    val fraction: Float get() = if (goal == 0) 0f else (value.toFloat() / goal).coerceIn(0f, 1f)
}

data class HomeUiState(
    val isLoading: Boolean = true,
    val kcal: Progress = Progress(),
    val protein: Progress = Progress(),
    val fat: Progress = Progress(),
    val carbs: Progress = Progress(),
    val water: Progress = Progress(),
    val mealKcal: Map<Meal, Int> = emptyMap(),
    val week: List<Pair<LocalDate, Double>> = emptyList(),
)

/** Калория мақсатын БЖУ граммына бөледі: ақуыз 20%, май 30%, көмірсу 50%. */
object MacroGoals {
    // 1 г ақуыз бен көмірсу: 4 ккал, 1 г май: 9 ккал.
    fun protein(kcal: Int): Int = (kcal * 0.20 / 4).roundToInt()
    fun fat(kcal: Int): Int = (kcal * 0.30 / 9).roundToInt()
    fun carbs(kcal: Int): Int = (kcal * 0.50 / 4).roundToInt()
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val diary: DiaryRepository,
    private val water: WaterRepository,
    private val settings: SettingsRepository,
    today: Flow<LocalDate> = todayFlow(),
) : ViewModel() {

    /** Төрт дерек көзінің кез келгені өзгерсе, экран өзі жаңарады. */
    val state: StateFlow<HomeUiState> = today.flatMapLatest { date ->
        combine(
            diary.observeDay(date),
            water.observeDay(date),
            settings.settings,
            diary.observeWeek(date),
        ) { entries, drinks, goals, week ->
            val goal = goals.calorieGoal
            HomeUiState(
                isLoading = false,
                kcal = Progress(entries.sumOf { it.kcal }.roundToInt(), goal),
                protein = Progress(entries.sumOf { it.protein }.roundToInt(), MacroGoals.protein(goal)),
                fat = Progress(entries.sumOf { it.fat }.roundToInt(), MacroGoals.fat(goal)),
                carbs = Progress(entries.sumOf { it.carbs }.roundToInt(), MacroGoals.carbs(goal)),
                water = Progress(drinks.sumOf { it.amountMl }, goals.waterGoalMl),
                mealKcal = Meal.entries.associateWith { meal ->
                    entries.filter { it.meal == meal }.sumOf { it.kcal }.roundToInt()
                },
                week = week,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun setCalorieGoal(kcal: Int) {
        viewModelScope.launch { settings.setCalorieGoal(kcal) }
    }

    fun addWater() {
        viewModelScope.launch { water.add(LocalDate.now(), GLASS_ML) }
    }

    fun reduceWater() {
        viewModelScope.launch { water.reduce(LocalDate.now(), GLASS_ML) }
    }

    companion object {
        const val GLASS_ML = 250
    }
}
