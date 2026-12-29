package com.meditrack.app.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.meditrack.app.MainActivity
import com.meditrack.app.R

/**
 * Helper for creating and managing notification channels and notifications.
 */
object NotificationHelper {

    const val CHANNEL_ID = "medicine_reminders"
    const val CHANNEL_NAME = "Medicine Reminders"

    const val ALARM_CHANNEL_ID = "medicine_alarms"
    const val ALARM_CHANNEL_NAME = "Medicine Alarms"

    const val EXPIRY_CHANNEL_ID = "expiry_alerts"
    const val EXPIRY_CHANNEL_NAME = "Expiry Alerts"

    /**
     * Creates the reminder and alarm notification channels. Safe to call multiple times.
     */
    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val reminderChannel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders to take your medicines on time"
                enableVibration(true)
            }
            manager.createNotificationChannel(reminderChannel)

            // Silent high-importance channel for AlarmService because AlarmService plays
            // the looping alarm ringtone on USAGE_ALARM directly via MediaPlayer.
            val alarmChannel = NotificationChannel(
                ALARM_CHANNEL_ID,
                ALARM_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen alarms when medicine dose time arrives"
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(alarmChannel)
        }
    }

    /**
     * Creates the expiry alerts notification channel. Safe to call multiple times.
     */
    fun createExpiryChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                EXPIRY_CHANNEL_ID,
                EXPIRY_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts when medicines are nearing their expiry date or have expired"
                enableVibration(false)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Builds a rich medication reminder/alarm notification with full-screen intent
     * and Take / Snooze / Dismiss action buttons.
     */
    fun buildReminderNotification(
        context: Context,
        notificationId: Int,
        medicineId: Long,
        medicineName: String,
        dosage: String,
        reminderTime: String,
        isAlarmRinging: Boolean = false,
        isSnooze: Boolean = false
    ): Notification {
        createChannel(context)

        val channelId = if (isAlarmRinging) ALARM_CHANNEL_ID else CHANNEL_ID

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val alarmActivityIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmService.EXTRA_MEDICINE_ID, medicineId)
            putExtra(AlarmService.EXTRA_MEDICINE_NAME, medicineName)
            putExtra(AlarmService.EXTRA_DOSAGE, dosage)
            putExtra(AlarmService.EXTRA_REMINDER_TIME, reminderTime)
            putExtra(AlarmService.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(AlarmService.EXTRA_IS_SNOOZE, isSnooze)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 200_000,
            alarmActivityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val takePendingIntent = createActionPendingIntent(
            context,
            AlarmActionReceiver.ACTION_TAKE,
            notificationId,
            notificationId + 300_000,
            medicineId,
            medicineName,
            dosage,
            reminderTime
        )
        val snoozePendingIntent = createActionPendingIntent(
            context,
            AlarmActionReceiver.ACTION_SNOOZE,
            notificationId,
            notificationId + 400_000,
            medicineId,
            medicineName,
            dosage,
            reminderTime
        )
        val dismissPendingIntent = createActionPendingIntent(
            context,
            AlarmActionReceiver.ACTION_DISMISS,
            notificationId,
            notificationId + 500_000,
            medicineId,
            medicineName,
            dosage,
            reminderTime
        )

        val titlePrefix = if (isSnooze) "Snoozed: " else ""
        val contentText = buildString {
            if (dosage.isNotBlank()) append("$dosage — ")
            append("Scheduled at $reminderTime")
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_medication)
            .setContentTitle("${titlePrefix}Time to take $medicineName")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(if (isAlarmRinging) fullScreenPendingIntent else openAppPendingIntent)
            .addAction(R.drawable.ic_medication, "Mark Taken", takePendingIntent)
            .addAction(R.drawable.ic_medication, "Snooze 10m", snoozePendingIntent)
            .addAction(R.drawable.ic_medication, "Dismiss", dismissPendingIntent)
            .setOngoing(isAlarmRinging)
            .setAutoCancel(!isAlarmRinging)

        if (isAlarmRinging) {
            builder.setFullScreenIntent(fullScreenPendingIntent, true)
        }

        return builder.build()
    }

    private fun createActionPendingIntent(
        context: Context,
        action: String,
        notificationId: Int,
        requestCode: Int,
        medicineId: Long,
        medicineName: String,
        dosage: String,
        reminderTime: String
    ): PendingIntent {
        val intent = Intent(context, AlarmActionReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmService.EXTRA_MEDICINE_ID, medicineId)
            putExtra(AlarmService.EXTRA_MEDICINE_NAME, medicineName)
            putExtra(AlarmService.EXTRA_DOSAGE, dosage)
            putExtra(AlarmService.EXTRA_REMINDER_TIME, reminderTime)
            putExtra(AlarmService.EXTRA_NOTIFICATION_ID, notificationId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    /**
     * Builds and shows a medication reminder notification.
     */
    fun showReminder(
        context: Context,
        notificationId: Int,
        medicineId: Long = -1L,
        medicineName: String,
        dosage: String,
        reminderTime: String,
        isSnooze: Boolean = false
    ) {
        val notification = buildReminderNotification(
            context = context,
            notificationId = notificationId,
            medicineId = medicineId,
            medicineName = medicineName,
            dosage = dosage,
            reminderTime = reminderTime,
            isAlarmRinging = false,
            isSnooze = isSnooze
        )
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(notificationId)
    }

    /**
     * Shows an expiry warning notification for a medicine expiring soon.
     */
    fun showExpiryWarning(
        context: Context,
        notificationId: Int,
        medicineName: String,
        daysUntilExpiry: Int
    ) {
        createExpiryChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 50000,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val (title, body) = if (daysUntilExpiry <= 0) {
            "⚠️ Medicine Expired" to "$medicineName has expired. Please dispose of it safely."
        } else {
            "⏰ Medicine Expiring Soon" to "$medicineName expires in $daysUntilExpiry day(s). Check your cabinet."
        }

        val notification = NotificationCompat.Builder(context, EXPIRY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_medication)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId + 50000, notification)
    }
}
