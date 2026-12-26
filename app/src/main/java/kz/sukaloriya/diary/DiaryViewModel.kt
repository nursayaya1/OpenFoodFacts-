package kz.sukaloriya.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.sukaloriya.diary.data.DiaryEntry
import kz.sukaloriya.diary.data.DiaryRepository
import kz.sukaloriya.diary.data.Meal
import java.time.LocalDate

data class DiaryUiState(
    val date: LocalDate,
    val isLoading: Boolean = true,
    val entries: List<DiaryEntry> = emptyList(),
) {
    val totalKcal: Double get() = entries.sumOf { it.kcal }

    fun entriesOf(meal: Meal): List<DiaryEntry> = entries.filter { it.meal == meal }
}

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryViewModel(private val repository: DiaryRepository) : ViewModel() {

    private val date = MutableStateFlow(LocalDate.now())

    /** Күн ауысқанда flatMapLatest ескі күннің Flow-ын тоқтатып, жаңасына жазылады. */
    val state: StateFlow<DiaryUiState> = date
        .flatMapLatest { day ->
            repository.observeDay(day).map { entries ->
                DiaryUiState(date = day, isLoading = false, entries = entries)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DiaryUiState(date.value))

    fun previousDay() = date.update { it.minusDays(1) }

    fun nextDay() = date.update { it.plusDays(1) }

    fun showToday() {
        date.value = LocalDate.now()
    }

    fun addManual(name: String, grams: Int, kcalPer100g: Int, meal: Meal) {
        viewModelScope.launch { repository.addManual(date.value, meal, name, grams, kcalPer100g) }
    }

    fun update(entry: DiaryEntry, grams: Int, meal: Meal) {
        viewModelScope.launch { repository.update(entry, grams, meal) }
    }

    fun delete(entry: DiaryEntry) {
        viewModelScope.launch { repository.delete(entry.id) }
    }
}
