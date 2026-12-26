package kz.sukaloriya.home

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kz.sukaloriya.diary.data.DiaryRepository
import kz.sukaloriya.diary.data.Meal
import kz.sukaloriya.fakes.FakeDiaryDao
import kz.sukaloriya.fakes.FakeSettings
import kz.sukaloriya.fakes.FakeWaterDao
import kz.sukaloriya.fakes.MainDispatcherRule
import kz.sukaloriya.fakes.product
import kz.sukaloriya.ui.numberInRange
import kz.sukaloriya.water.WaterRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HomeTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val today = LocalDate.now()
    private val diary = DiaryRepository(FakeDiaryDao())
    private val water = WaterRepository(FakeWaterDao())
    // lazy: ViewModel MainDispatcherRule іске қосылғаннан кейін құрылуы керек.
    private val viewModel by lazy { HomeViewModel(diary, water, FakeSettings(), today = flowOf(today)) }

    @Test
    fun `summary combines diary water and goals`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

        diary.addProduct(today, Meal.LUNCH, product(kcal = 250.0), grams = 200)
        diary.addProduct(today.minusDays(1), Meal.LUNCH, product(kcal = 100.0), grams = 100)
        water.add(today, 500)
        viewModel.setCalorieGoal(1000)

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(Progress(500, 1000), state.kcal)
        assertEquals(Progress(6, 50), state.protein)
        assertEquals(Progress(500, 2000), state.water)
        assertEquals(500, state.mealKcal[Meal.LUNCH])
        assertEquals(0, state.mealKcal[Meal.DINNER])
        assertEquals(listOf(100.0, 500.0), state.week.takeLast(2).map { it.second })
    }

    @Test
    fun `over the goal gives negative rest and full ring`() {
        val kcal = Progress(value = 2300, goal = 2000)
        assertEquals(-300, kcal.left)
        assertEquals(1f, kcal.fraction, 0.001f)
    }

    @Test
    fun `macro goals follow the calorie goal`() {
        assertEquals(100, MacroGoals.protein(2000))
        assertEquals(67, MacroGoals.fat(2000))
        assertEquals(250, MacroGoals.carbs(2000))
    }

    @Test
    fun `water can be changed from home`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        viewModel.addWater()
        viewModel.addWater()
        viewModel.reduceWater()
        assertEquals(250, viewModel.state.value.water.value)
    }

    @Test
    fun `wrong numbers are rejected`() {
        assertEquals(2000, numberInRange(" 2000 ", 800..6000))
        assertNull(numberInRange("", 800..6000))
        assertNull(numberInRange("12.5", 1..100))
        assertNull(numberInRange("99999999999", 1..100))
    }
}
