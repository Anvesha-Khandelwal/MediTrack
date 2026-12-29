package com.meditrack.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.meditrack.app.data.MediTrackDatabase
import com.meditrack.app.data.SettingsStore
import com.meditrack.app.util.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Receives alarm broadcasts when a medicine dose time arrives.
 * Starts [AlarmService] (ringtone + vibration + full-screen alarm + notification) when alarm sound
 * is enabled, or posts a high-priority notification via [NotificationHelper] when muted.
 * After firing, reschedules the alarm for the next day.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val medicineId = intent.getLongExtra(AlarmService.EXTRA_MEDICINE_ID, -1L)
        val medicineName = intent.getStringExtra(AlarmService.EXTRA_MEDICINE_NAME) ?: "Medicine"
        val dosage = intent.getStringExtra(AlarmService.EXTRA_DOSAGE) ?: ""
        val reminderTime = intent.getStringExtra(AlarmService.EXTRA_REMINDER_TIME) ?: ""
        val isSnooze = intent.getBooleanExtra(AlarmService.EXTRA_IS_SNOOZE, false)
        val isTestAlarm = intent.getBooleanExtra("is_test_alarm", false)

        if (medicineId == -1L && !isTestAlarm) return

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "MediTrack:ReminderReceiverWakeLock"
        ).apply { acquire(15_000L) }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsStore(context)
                val notificationsEnabled = settings.notificationsEnabled.first()
                if (!notificationsEnabled && !isTestAlarm) {
                    return@launch
                }

                val db = MediTrackDatabase.getInstance(context)
                val today = DateTimeUtils.todayIso()

                var shouldFire = true
                if (!isTestAlarm) {
                    val medicine = db.medicineDao().getById(medicineId)
                    if (medicine == null) {
                        shouldFire = false
                    } else {
                        val inDateRange = medicine.startDate <= today &&
                            (medicine.endDate == null || medicine.endDate >= today)
                        if (!inDateRange) {
                            shouldFire = false
                        } else if (!isSnooze) {
                            // Don't ring if the user already marked this dose today
                            val existingDose = db.doseDao().getDose(medicineId, reminderTime, today)
                            if (existingDose != null) {
                                shouldFire = false
                            }
                        }

                        // Reschedule for tomorrow if treatment hasn't ended
                        if (!isSnooze && (medicine.endDate == null || medicine.endDate >= today)) {
                            ReminderScheduler.scheduleMedicineReminders(context, medicine)
                        }
                    }
                }

                if (!shouldFire) return@launch

                val notifId = if (isTestAlarm) {
                    99999
                } else {
                    ReminderScheduler.getRequestCode(medicineId, reminderTime)
                }

                val alarmSoundEnabled = settings.alarmSoundEnabled.first()
                if (alarmSoundEnabled) {
                    val serviceIntent = Intent(context, AlarmService::class.java).apply {
                        putExtra(AlarmService.EXTRA_MEDICINE_ID, medicineId)
                        putExtra(AlarmService.EXTRA_MEDICINE_NAME, medicineName)
                        putExtra(AlarmService.EXTRA_DOSAGE, dosage)
                        putExtra(AlarmService.EXTRA_REMINDER_TIME, reminderTime)
                        putExtra(AlarmService.EXTRA_NOTIFICATION_ID, notifId)
                        putExtra(AlarmService.EXTRA_IS_SNOOZE, isSnooze)
                    }
                    try {
                        ContextCompat.startForegroundService(context, serviceIntent)
                    } catch (e: Exception) {
                        Log.e("ReminderReceiver", "Could not start AlarmService, falling back to notification: ${e.message}")
                        NotificationHelper.showReminder(
                            context = context,
                            notificationId = notifId,
                            medicineId = medicineId,
                            medicineName = medicineName,
                            dosage = dosage,
                            reminderTime = reminderTime,
                            isSnooze = isSnooze
                        )
                    }
                } else {
                    NotificationHelper.showReminder(
                        context = context,
                        notificationId = notifId,
                        medicineId = medicineId,
                        medicineName = medicineName,
                        dosage = dosage,
                        reminderTime = reminderTime,
                        isSnooze = isSnooze
                    )
                }
            } catch (e: Exception) {
                Log.e("ReminderReceiver", "Failed to handle reminder: ${e.message}")
            } finally {
                if (wakeLock.isHeld) {
                    wakeLock.release()
                }
                pendingResult.finish()
            }
        }
    }
}
