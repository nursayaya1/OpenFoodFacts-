package kz.sukaloriya.water.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import kz.sukaloriya.settings.SettingsRepository
import kz.sukaloriya.water.WaterRepository
import java.time.LocalDateTime

/** Worker-ді Android өзі құрады, сондықтан керекті объектілерді Application осы арқылы береді. */
interface ReminderDependencies {
    val settings: SettingsRepository
    val waterRepository: WaterRepository
}

/** Қолданба жабық тұрса да, WorkManager осы жұмысты белгіленген аралықпен іске қосады. */
class WaterReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as ReminderDependencies
        val now = LocalDateTime.now()
        val goal = app.settings.settings.first().waterGoalMl
        val drunk = app.waterRepository.totalForDay(now.toLocalDate())

        val force = inputData.getBoolean(KEY_FORCE, false)
        if (force || ReminderPolicy.shouldRemind(now.hour, drunk, goal)) {
            WaterNotifier.show(applicationContext, drunk, goal)
        }
        return Result.success()
    }

    companion object {
        const val KEY_FORCE = "force"
    }
}
