package kz.sukaloriya

import android.app.Application
import kz.sukaloriya.core.AppContainer
import kz.sukaloriya.water.reminder.ReminderDependencies
import kz.sukaloriya.water.reminder.WaterNotifier

class SuKaloriyaApp : Application(), ReminderDependencies {
    lateinit var container: AppContainer
        private set

    override val settings get() = container.settings
    override val waterRepository get() = container.waterRepository

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        WaterNotifier.createChannel(this)
    }
}
