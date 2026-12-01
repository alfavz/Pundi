package id.pundi.app.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import id.pundi.app.domain.ReminderScheduleCalculator
import id.pundi.app.model.ReminderItem
import java.time.ZonedDateTime

class ReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Pengingat Menabung",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Notifikasi pengingat jadwal menabung dari Pundi"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun canScheduleExact(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun schedule(reminder: ReminderItem, now: ZonedDateTime = ZonedDateTime.now()) {
        if (!reminder.isEnabled) {
            cancel(reminder.requestCode)
            return
        }
        ensureNotificationChannel()
        val triggerAtMillis = ReminderScheduleCalculator.computeNextTriggerMillis(
            hour = reminder.hour,
            minute = reminder.minute,
            repeatDays = reminder.repeatDays,
            now = now,
        )
        val pendingIntent = buildAlarmPendingIntent(reminder)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun cancel(requestCode: Int) {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun rescheduleAll(reminders: List<ReminderItem>) {
        ensureNotificationChannel()
        for (reminder in reminders) {
            if (reminder.isEnabled) {
                schedule(reminder)
            } else {
                cancel(reminder.requestCode)
            }
        }
    }

    private fun buildAlarmPendingIntent(reminder: ReminderItem): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_GOAL_ID, reminder.goalId)
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_MESSAGE, reminder.message)
            putExtra(EXTRA_REQUEST_CODE, reminder.requestCode)
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_ID = "pundi_reminders"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_GOAL_ID = "extra_goal_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_REQUEST_CODE = "extra_request_code"
    }
}
