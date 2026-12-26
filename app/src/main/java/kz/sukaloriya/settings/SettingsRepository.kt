package kz.sukaloriya.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Settings(
    val calorieGoal: Int = 2000,
    val waterGoalMl: Int = 2000,
    val reminderEnabled: Boolean = false,
    val reminderIntervalHours: Int = 2,
)

interface SettingsRepository {
    val settings: Flow<Settings>
    suspend fun setCalorieGoal(kcal: Int)
    suspend fun setWaterGoal(ml: Int)
    suspend fun setReminder(enabled: Boolean, intervalHours: Int)
}

private val Context.dataStore by preferencesDataStore("settings")

class DataStoreSettings(private val context: Context) : SettingsRepository {

    override val settings: Flow<Settings> = context.dataStore.data.map { prefs ->
        val default = Settings()
        Settings(
            calorieGoal = prefs[CALORIE_GOAL] ?: default.calorieGoal,
            waterGoalMl = prefs[WATER_GOAL] ?: default.waterGoalMl,
            reminderEnabled = prefs[REMINDER_ENABLED] ?: default.reminderEnabled,
            reminderIntervalHours = prefs[REMINDER_INTERVAL] ?: default.reminderIntervalHours,
        )
    }

    override suspend fun setCalorieGoal(kcal: Int) {
        context.dataStore.edit { it[CALORIE_GOAL] = kcal }
    }

    override suspend fun setWaterGoal(ml: Int) {
        context.dataStore.edit { it[WATER_GOAL] = ml }
    }

    override suspend fun setReminder(enabled: Boolean, intervalHours: Int) {
        context.dataStore.edit {
            it[REMINDER_ENABLED] = enabled
            it[REMINDER_INTERVAL] = intervalHours
        }
    }

    private companion object {
        val CALORIE_GOAL = intPreferencesKey("calorie_goal")
        val WATER_GOAL = intPreferencesKey("water_goal")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_INTERVAL = intPreferencesKey("reminder_interval")
    }
}
