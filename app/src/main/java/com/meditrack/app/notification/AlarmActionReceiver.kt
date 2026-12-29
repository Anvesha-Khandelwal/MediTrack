package com.meditrack.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.meditrack.app.data.DoseEntity
import com.meditrack.app.data.MediTrackDatabase
import com.meditrack.app.util.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles user actions from the alarm notification or [AlarmActivity]:
 * - [ACTION_TAKE]: Marks the dose as TAKEN in the database, stops the alarm, cancels the notification.
 * - [ACTION_SNOOZE]: Schedules a snooze alarm 10 minutes later, stops the alarm, cancels the notification.
 * - [ACTION_DISMISS]: Stops the alarm and cancels the notification.
 */
class AlarmActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TAKE = "com.meditrack.app.ACTION_ALARM_TAKE"
        const val ACTION_SNOOZE = "com.meditrack.app.ACTION_ALARM_SNOOZE"
        const val ACTION_DISMISS = "com.meditrack.app.ACTION_ALARM_DISMISS"
        const val ACTION_ALARM_HANDLED = "com.meditrack.app.ACTION_ALARM_HANDLED"
        const val SNOOZE_MINUTES = 10
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val medicineId = intent.getLongExtra(AlarmService.EXTRA_MEDICINE_ID, -1L)
        val medicineName = intent.getStringExtra(AlarmService.EXTRA_MEDICINE_NAME) ?: "Medicine"
        val dosage = intent.getStringExtra(AlarmService.EXTRA_DOSAGE) ?: ""
        val reminderTime = intent.getStringExtra(AlarmService.EXTRA_REMINDER_TIME) ?: ""
        val notificationId = intent.getIntExtra(AlarmService.EXTRA_NOTIFICATION_ID, 1001)

        // Immediately stop ringing & dismiss the notification
        context.stopService(Intent(context, AlarmService::class.java))
        NotificationHelper.cancelNotification(context, notificationId)

        // Notify AlarmActivity (if open) to close
        context.sendBroadcast(Intent(ACTION_ALARM_HANDLED).setPackage(context.packageName))

        when (action) {
            ACTION_TAKE -> {
                if (medicineId > 0L && reminderTime.isNotBlank()) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val doseDao = MediTrackDatabase.getInstance(context).doseDao()
                            val today = DateTimeUtils.todayIso()
                            val existing = doseDao.getDose(medicineId, reminderTime, today)
                            if (existing == null) {
                                doseDao.insert(
                                    DoseEntity(
                                        medicineId = medicineId,
                                        medicineName = medicineName,
                                        reminderTime = reminderTime,
                                        date = today,
                                        status = "TAKEN"
                                    )
                                )
                            }
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            ACTION_SNOOZE -> {
                ReminderScheduler.scheduleSnoozeAlarm(
                    context = context,
                    medicineId = medicineId,
                    medicineName = medicineName,
                    dosage = dosage,
                    reminderTime = reminderTime,
                    delayMinutes = SNOOZE_MINUTES
                )
            }

            ACTION_DISMISS -> {
                // Already stopped service and cancelled notification
            }
        }
    }
}
