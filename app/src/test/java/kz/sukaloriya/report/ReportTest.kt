package kz.sukaloriya.report

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kz.sukaloriya.diary.data.DiaryRepository
import kz.sukaloriya.diary.data.Meal
import kz.sukaloriya.fakes.FakeDiaryDao
import kz.sukaloriya.fakes.FakeSettings
import kz.sukaloriya.fakes.FakeWaterDao
import kz.sukaloriya.fakes.FakeWeightDao
import kz.sukaloriya.fakes.MainDispatcherRule
import kz.sukaloriya.fakes.product
import kz.sukaloriya.water.WaterRepository
import kz.sukaloriya.weight.WeightEntry
import kz.sukaloriya.weight.WeightRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ReportTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val today = LocalDate.now()
    private val diary = DiaryRepository(FakeDiaryDao())
    private val water = WaterRepository(FakeWaterDao())
    // lazy: ViewModel MainDispatcherRule іске қосылғаннан кейін құрылуы керек.
    private val viewModel by lazy { ReportViewModel(diary, water, FakeSettings(), today = flowOf(today)) }

    @Test
    fun `day shows calories macros and water`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        val yesterday = today.minusDays(1)
        diary.addProduct(yesterday, Meal.LUNCH, product(kcal = 60.0), grams = 200)
        diary.addManual(yesterday, Meal.DINNER, "Palau", grams = 100, kcalPer100g = 200)
        water.add(yesterday, 500)
        assertEquals(today, viewModel.state.value.selected?.date)

        viewModel.select(yesterday)

        val day = viewModel.state.value.selected!!
        assertEquals(yesterday, day.date)
        assertEquals(320.0, day.food.kcal, 0.01)
        assertEquals(6.0, day.food.protein, 0.01)
        assertEquals(6.4, day.food.fat, 0.01)
        assertEquals(9.4, day.food.carbs, 0.01)
        assertEquals(200.0, day.food.kcalWithoutMacros, 0.01)
        assertEquals(500, day.waterMl)
    }

    @Test
    fun `day outside the week falls back to today`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        viewModel.select(today.minusDays(7))
        assertEquals(7, viewModel.state.value.days.size)
        assertEquals(today, viewModel.state.value.selected?.date)
    }

    @Test
    fun `weight is saved once a day`() = runTest {
        val weight = WeightRepository(FakeWeightDao())
        weight.save(today, 61.0)
        weight.save(today.minusDays(3), 62.5)
        weight.save(today, 60.5)

        val expected = listOf(
            WeightEntry(today.minusDays(3).toEpochDay(), 62.5),
            WeightEntry(today.toEpochDay(), 60.5),
        )
        assertEquals(expected, weight.history.first())
    }
}
