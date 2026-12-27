package kz.sukaloriya.profile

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
import kz.sukaloriya.fakes.FakeWeightDao
import kz.sukaloriya.fakes.MainDispatcherRule
import kz.sukaloriya.home.Progress
import kz.sukaloriya.settings.Sex
import kz.sukaloriya.settings.UserProfile
import kz.sukaloriya.ui.decimalInRange
import kz.sukaloriya.water.WaterRepository
import kz.sukaloriya.weight.WeightRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val today = LocalDate.now()
    private val diary = DiaryRepository(FakeDiaryDao())
    // lazy: ViewModel MainDispatcherRule іске қосылғаннан кейін құрылуы керек.
    private val viewModel by lazy {
        ProfileViewModel(
            FakeSettings(),
            WeightRepository(FakeWeightDao()),
            diary,
            WaterRepository(FakeWaterDao()),
            today = flowOf(today),
        )
    }

    @Test
    fun `norm appears when profile is full and becomes the goal`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        diary.addManual(today, Meal.LUNCH, "Palau", grams = 200, kcalPer100g = 200)

        viewModel.saveProfile(UserProfile("Aru", Sex.FEMALE, age = 20, heightCm = 165))
        assertNull(viewModel.state.value.norm)
        viewModel.saveWeight(60.0)

        val norm = viewModel.state.value.norm!!
        assertEquals(1640, norm)
        viewModel.setCalorieGoal(norm)
        assertEquals(Progress(400, 1640), viewModel.state.value.kcal)
        assertEquals("Aru", viewModel.state.value.profile.name)
    }

    @Test
    fun `weight accepts comma and rejects wrong text`() {
        assertEquals(62.5, decimalInRange("62,5", 30..300)!!, 0.001)
        assertEquals(62.3, decimalInRange(" 62.34 ", 30..300)!!, 0.001)
        assertNull(decimalInRange("", 30..300))
        assertNull(decimalInRange("29.9", 30..300))
        assertNull(decimalInRange("NaN", 30..300))
    }
}
