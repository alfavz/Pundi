package id.pundi.app.reminder

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import id.pundi.app.MainActivity
import id.pundi.app.R
import id.pundi.app.data.PundiRepository

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_ID) ?: return
        val goalId = intent.getStringExtra(ReminderScheduler.EXTRA_GOAL_ID)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Waktunya Menabung"
        val message = intent.getStringExtra(ReminderScheduler.EXTRA_MESSAGE)
            ?: "Jangan lupa sisihkan tabunganmu hari ini di Pundi."
        val requestCode = intent.getIntExtra(ReminderScheduler.EXTRA_REQUEST_CODE, 1001)

        val scheduler = ReminderScheduler(context)
        scheduler.ensureNotificationChannel()

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (goalId != null) {
                    putExtra(ReminderScheduler.EXTRA_GOAL_ID, goalId)
                }
            }
            val tapPendingIntent = PendingIntent.getActivity(
                context,
                requestCode,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(tapPendingIntent)
                .build()

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(requestCode, notification)
        }

        val repo = PundiRepository(context)
        val stored = repo.getReminderByIdSync(reminderId)
        if (stored != null && stored.isEnabled) {
            scheduler.schedule(stored)
        }
    }
}
