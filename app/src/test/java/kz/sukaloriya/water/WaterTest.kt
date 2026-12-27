package kz.sukaloriya.water

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kz.sukaloriya.fakes.FakeScheduler
import kz.sukaloriya.fakes.FakeSettings
import kz.sukaloriya.fakes.FakeWaterDao
import kz.sukaloriya.fakes.MainDispatcherRule
import kz.sukaloriya.water.reminder.ReminderPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class WaterTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val scheduler = FakeScheduler()

    // lazy: ViewModel MainDispatcherRule іске қосылғаннан кейін құрылуы керек.
    private val viewModel by lazy {
        WaterViewModel(
            WaterRepository(FakeWaterDao()),
            FakeSettings(),
            scheduler,
            today = flowOf(LocalDate.now()),
        )
    }

    @Test
    fun `water is added and reduced but never below zero`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

        viewModel.add(250)
        viewModel.add(500)
        assertEquals(750, viewModel.state.value.totalMl)

        viewModel.reduce(200)
        assertEquals(listOf(300, 250), viewModel.state.value.entries.map { it.amountMl })

        viewModel.reduce(400)
        assertEquals(listOf(150), viewModel.state.value.entries.map { it.amountMl })

        viewModel.reduce(500)
        assertEquals(0, viewModel.state.value.totalMl)
    }

    @Test
    fun `glass is full at the goal and percent shows the rest`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

        viewModel.setGoal(500)
        viewModel.add(250)
        assertEquals(50, viewModel.state.value.percent)
        assertEquals(0.5f, viewModel.state.value.progress, 0.001f)
        viewModel.add(500)
        assertEquals(150, viewModel.state.value.percent)
        assertEquals(1f, viewModel.state.value.progress, 0.001f)
    }

    @Test
    fun `week has water of seven days`() = runTest {
        val today = LocalDate.now()
        val water = WaterRepository(FakeWaterDao())
        water.add(today, 250)
        water.add(today, 500)
        water.add(today.minusDays(6), 300)
        water.add(today.minusDays(7), 999)

        val week = water.observeWeek(today).first()

        assertEquals(7, week.size)
        assertEquals(750, week[today])
        assertEquals(0, week[today.minusDays(1)])
        assertEquals(1050, week.values.sum())
    }

    @Test
    fun `reminder switch schedules and cancels work`() = runTest {
        viewModel.setReminder(enabled = true, intervalHours = 3)
        assertEquals(3, scheduler.intervalHours)

        viewModel.setReminder(enabled = false, intervalHours = 3)
        assertNull(scheduler.intervalHours)
    }

    @Test
    fun `reminder is silent at night and after the goal`() {
        assertTrue(ReminderPolicy.shouldRemind(hour = 8, drunkMl = 0, goalMl = 2000))
        assertTrue(ReminderPolicy.shouldRemind(hour = 21, drunkMl = 1999, goalMl = 2000))
        assertFalse(ReminderPolicy.shouldRemind(hour = 22, drunkMl = 0, goalMl = 2000))
        assertFalse(ReminderPolicy.shouldRemind(hour = 7, drunkMl = 0, goalMl = 2000))
        assertFalse(ReminderPolicy.shouldRemind(hour = 12, drunkMl = 2000, goalMl = 2000))
    }
}
