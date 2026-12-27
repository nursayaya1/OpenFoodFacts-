package kz.sukaloriya.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kz.sukaloriya.settings.Settings
import kz.sukaloriya.settings.SettingsRepository
import kz.sukaloriya.settings.UserProfile
import kz.sukaloriya.water.DayWater
import kz.sukaloriya.water.WaterDao
import kz.sukaloriya.water.WaterEntry
import kz.sukaloriya.water.reminder.ReminderScheduler

class FakeWaterDao : WaterDao {
    val entries = MutableStateFlow(emptyList<WaterEntry>())

    override suspend fun update(entry: WaterEntry) =
        entries.update { list -> list.map { if (it.id == entry.id) entry else it } }

    override suspend fun getDay(epochDay: Long) =
        entries.value.filter { it.epochDay == epochDay }.reversed()

    override suspend fun insert(entry: WaterEntry) =
        entries.update { it + entry.copy(id = it.size + 1L) }

    override suspend fun delete(id: Long) = entries.update { list -> list.filter { it.id != id } }

    override fun observeDay(epochDay: Long): Flow<List<WaterEntry>> =
        entries.map { list -> list.filter { it.epochDay == epochDay }.reversed() }

    override fun observeTotals(from: Long, to: Long): Flow<List<DayWater>> = entries.map { list ->
        list.filter { it.epochDay in from..to }
            .groupBy { it.epochDay }
            .map { (day, items) -> DayWater(day, items.sumOf { it.amountMl }) }
    }

    override suspend fun totalForDay(epochDay: Long) =
        entries.value.filter { it.epochDay == epochDay }.sumOf { it.amountMl }
}

class FakeSettings : SettingsRepository {
    override val settings = MutableStateFlow(Settings())

    override suspend fun setCalorieGoal(kcal: Int) = settings.update { it.copy(calorieGoal = kcal) }

    override suspend fun setWaterGoal(ml: Int) = settings.update { it.copy(waterGoalMl = ml) }

    override suspend fun setReminder(enabled: Boolean, intervalHours: Int) =
        settings.update { it.copy(reminderEnabled = enabled, reminderIntervalHours = intervalHours) }

    override suspend fun setProfile(profile: UserProfile) = settings.update { it.copy(profile = profile) }
}

class FakeScheduler : ReminderScheduler {
    /** null: еске салу өшірулі. */
    var intervalHours: Int? = null

    override fun schedule(intervalHours: Int) {
        this.intervalHours = intervalHours
    }

    override fun cancel() {
        intervalHours = null
    }

    override fun showNow() = Unit
}
