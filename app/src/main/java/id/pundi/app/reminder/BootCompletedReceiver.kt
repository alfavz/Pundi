package id.pundi.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.pundi.app.data.PundiRepository

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val repo = PundiRepository(context)
            val enabled = repo.getEnabledRemindersSync()
            ReminderScheduler(context).rescheduleAll(enabled)
        }
    }
}
