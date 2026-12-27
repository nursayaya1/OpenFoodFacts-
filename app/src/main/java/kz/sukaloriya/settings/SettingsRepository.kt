package kz.sukaloriya.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kz.sukaloriya.R

enum class Sex(@StringRes val titleRes: Int) {
    FEMALE(R.string.sex_female),
    MALE(R.string.sex_male),
}

enum class Activity(@StringRes val titleRes: Int, val factor: Double) {
    LOW(R.string.activity_low, 1.2),
    LIGHT(R.string.activity_light, 1.375),
    MEDIUM(R.string.activity_medium, 1.55),
    HIGH(R.string.activity_high, 1.725),
}

/** Осы телефондағы профиль. Толтырылмаған өріс: null. Салмақ тарихы Room-да бөлек тұр. */
data class UserProfile(
    val name: String = "",
    val sex: Sex? = null,
    val age: Int? = null,
    val heightCm: Int? = null,
    val activity: Activity = Activity.LOW,
)

data class Settings(
    val calorieGoal: Int = 2000,
    val waterGoalMl: Int = 2000,
    val reminderEnabled: Boolean = false,
    val reminderIntervalHours: Int = 2,
    val profile: UserProfile = UserProfile(),
)

interface SettingsRepository {
    val settings: Flow<Settings>
    suspend fun setCalorieGoal(kcal: Int)
    suspend fun setWaterGoal(ml: Int)
    suspend fun setReminder(enabled: Boolean, intervalHours: Int)
    suspend fun setProfile(profile: UserProfile)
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
            profile = UserProfile(
                name = prefs[NAME].orEmpty(),
                sex = Sex.entries.find { it.name == prefs[SEX] },
                age = prefs[AGE],
                heightCm = prefs[HEIGHT],
                activity = Activity.entries.find { it.name == prefs[ACTIVITY] } ?: default.profile.activity,
            ),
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

    override suspend fun setProfile(profile: UserProfile) {
        context.dataStore.edit {
            it[NAME] = profile.name
            it.setOrRemove(SEX, profile.sex?.name)
            it.setOrRemove(AGE, profile.age)
            it.setOrRemove(HEIGHT, profile.heightCm)
            it[ACTIVITY] = profile.activity.name
        }
    }

    private fun <T> MutablePreferences.setOrRemove(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else set(key, value)
    }

    private companion object {
        val CALORIE_GOAL = intPreferencesKey("calorie_goal")
        val WATER_GOAL = intPreferencesKey("water_goal")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_INTERVAL = intPreferencesKey("reminder_interval")
        val NAME = stringPreferencesKey("profile_name")
        val SEX = stringPreferencesKey("profile_sex")
        val AGE = intPreferencesKey("profile_age")
        val HEIGHT = intPreferencesKey("profile_height")
        val ACTIVITY = stringPreferencesKey("profile_activity")
    }
}
