package kz.sukaloriya.core

import android.content.Context
import kz.sukaloriya.diary.data.DiaryRepository
import kz.sukaloriya.search.data.OpenFoodFactsApi
import kz.sukaloriya.search.data.ProductRepository
import kz.sukaloriya.settings.DataStoreSettings
import kz.sukaloriya.settings.SettingsRepository
import kz.sukaloriya.water.WaterRepository
import kz.sukaloriya.water.reminder.ReminderScheduler
import kz.sukaloriya.water.reminder.WorkManagerReminderScheduler

/** Қолмен жасалған DI: барлық ортақ объект осы жерде бір рет құрылады. */
class AppContainer(context: Context) {
    private val database = AppDatabase.create(context)

    val settings: SettingsRepository = DataStoreSettings(context)
    val productRepository = ProductRepository(OpenFoodFactsApi.create(), database.productDao())
    val diaryRepository = DiaryRepository(database.diaryDao())
    val waterRepository = WaterRepository(database.waterDao())
    val reminderScheduler: ReminderScheduler = WorkManagerReminderScheduler(context)
}
