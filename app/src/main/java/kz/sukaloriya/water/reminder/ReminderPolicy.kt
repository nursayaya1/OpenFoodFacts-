package kz.sukaloriya.water.reminder

/** Еске салу ережесі. Android-қа тәуелсіз, сондықтан жай JUnit-пен тексеріледі. */
object ReminderPolicy {
    private val ACTIVE_HOURS = 8..21

    fun shouldRemind(hour: Int, drunkMl: Int, goalMl: Int): Boolean =
        hour in ACTIVE_HOURS && drunkMl < goalMl
}
