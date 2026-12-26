package kz.sukaloriya.water.reminder

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

interface ReminderScheduler {
    fun schedule(intervalHours: Int)
    fun cancel()
    fun showNow()
}

class WorkManagerReminderScheduler(private val context: Context) : ReminderScheduler {

    override fun schedule(intervalHours: Int) {
        val interval = intervalHours.toLong()
        val request = PeriodicWorkRequestBuilder<WaterReminderWorker>(interval, TimeUnit.HOURS)
            .setInitialDelay(interval, TimeUnit.HOURS)
            .build()
        // Unique: бірнеше рет қосылса да, тек бір жұмыс қалады.
        // CANCEL_AND_REENQUEUE: аралық өзгерсе, жаңа уақытпен қайта басталады.
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            request,
        )
    }

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    /** Қорғауда көрсетуге ыңғайлы: ережені тексермей, хабарламаны бірден шығарады. */
    override fun showNow() {
        val request = OneTimeWorkRequestBuilder<WaterReminderWorker>()
            .setInputData(workDataOf(WaterReminderWorker.KEY_FORCE to true))
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }

    private companion object {
        const val WORK_NAME = "water_reminder"
    }
}
