package kz.sukaloriya.diary

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kz.sukaloriya.diary.data.DayNutrition
import kz.sukaloriya.diary.data.DiaryRepository
import kz.sukaloriya.diary.data.Meal
import kz.sukaloriya.fakes.FakeDiaryDao
import kz.sukaloriya.fakes.MainDispatcherRule
import kz.sukaloriya.fakes.product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val today = LocalDate.now()
    private val repository = DiaryRepository(FakeDiaryDao())

    @Test
    fun `calories are calculated for eaten grams`() = runTest {
        repository.addProduct(today, Meal.LUNCH, product(kcal = 60.0), grams = 250)

        val entry = repository.observeDay(today).first().single()

        assertEquals(150.0, entry.kcal, 0.01)
        assertEquals(7.5, entry.protein, 0.01)
    }

    @Test
    fun `week has seven days and empty days are zero`() = runTest {
        repository.addManual(today, Meal.LUNCH, "Palau", grams = 200, kcalPer100g = 200)
        repository.addManual(today, Meal.DINNER, "Soup", grams = 100, kcalPer100g = 50)
        repository.addManual(today.minusDays(6), Meal.LUNCH, "Bread", grams = 100, kcalPer100g = 250)
        repository.addManual(today.minusDays(7), Meal.LUNCH, "Old", grams = 100, kcalPer100g = 999)

        val week = repository.observeWeek(today).first()

        assertEquals(7, week.size)
        assertEquals(DayNutrition(today.minusDays(6).toEpochDay(), kcal = 250.0, kcalWithoutMacros = 250.0), week.first())
        assertEquals(450.0, week.last().kcal, 0.01)
        assertTrue(week.subList(1, 6).all { it.kcal == 0.0 })
    }

    @Test
    fun `screen shows only the selected day and updates after delete`() = runTest {
        val viewModel = DiaryViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

        viewModel.addManual("Tea", grams = 200, kcalPer100g = 10, meal = Meal.BREAKFAST)
        viewModel.addManual("Palau", grams = 100, kcalPer100g = 200, meal = Meal.LUNCH)
        assertEquals("Tea", viewModel.state.value.entriesOf(Meal.BREAKFAST).single().name)
        assertEquals(220.0, viewModel.state.value.totalKcal, 0.01)

        viewModel.previousDay()
        assertTrue(viewModel.state.value.entries.isEmpty())

        viewModel.nextDay()
        viewModel.delete(viewModel.state.value.entriesOf(Meal.LUNCH).single())
        assertEquals(20.0, viewModel.state.value.totalKcal, 0.01)
    }

    @Test
    fun `edited grams change calories and meal`() = runTest {
        repository.addProduct(today, Meal.LUNCH, product(kcal = 60.0), grams = 100)
        val entry = repository.observeDay(today).first().single()

        repository.update(entry, grams = 250, meal = Meal.DINNER)

        val edited = repository.observeDay(today).first().single()
        assertEquals(entry.id, edited.id)
        assertEquals(Meal.DINNER, edited.meal)
        assertEquals(150.0, edited.kcal, 0.01)
        assertEquals(7.5, edited.protein, 0.01)
    }

    @Test
    fun `meal is suggested by hour`() {
        assertEquals(Meal.BREAKFAST, Meal.forHour(8))
        assertEquals(Meal.LUNCH, Meal.forHour(13))
        assertEquals(Meal.DINNER, Meal.forHour(19))
        assertEquals(Meal.SNACK, Meal.forHour(2))
    }
}
