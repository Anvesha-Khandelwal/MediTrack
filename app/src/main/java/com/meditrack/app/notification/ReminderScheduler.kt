package com.meditrack.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.meditrack.app.MainActivity
import com.meditrack.app.data.MedicineEntity
import com.meditrack.app.util.DateTimeUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Schedules and cancels exact alarms for medicine reminders using [AlarmManager].
 * Uses [AlarmManager.setAlarmClock] when exact alarms are permitted so medicine alarms
 * wake the device reliably out of Doze mode at the scheduled time.
 */
object ReminderScheduler {

    private const val TAG = "ReminderScheduler"
    private const val SNOOZE_CODE_OFFSET = 1_000_000
    private const val TEST_ALARM_REQUEST_CODE = 9_999_999

    /**
     * Schedules daily alarms for all reminder times of a medicine,
     * respecting its startDate and endDate.
     */
    fun scheduleMedicineReminders(context: Context, medicine: MedicineEntity) {
        val today = DateTimeUtils.todayIso()
        if (medicine.endDate != null && medicine.endDate < today) {
            return
        }

        val times = medicine.reminderTimes.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        for (time in times) {
            scheduleAlarm(
                context = context,
                medicineId = medicine.id,
                medicineName = medicine.name,
                dosage = medicine.dosage,
                timeStr = time,
                startDate = medicine.startDate
            )
        }
    }

    /**
     * Schedules a single alarm for one time slot.
     */
    private fun scheduleAlarm(
        context: Context,
        medicineId: Long,
        medicineName: String,
        dosage: String,
        timeStr: String,  // "HH:mm"
        startDate: String
    ) {
        val parts = timeStr.split(":")
        if (parts.size < 2) return
        val hour = parts[0].toIntOrNull() ?: return
        val minute = parts[1].toIntOrNull() ?: return

        val requestCode = getRequestCode(medicineId, timeStr)
        val calendar = Calendar.getInstance().apply {
            // If startDate is in the future, start from startDate
            val today = DateTimeUtils.todayIso()
            if (startDate > today) {
                try {
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    sdf.parse(startDate)?.let { date -> time = date }
                } catch (_: Exception) {
                }
            }
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // If the time has already passed today, schedule for tomorrow
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(AlarmService.EXTRA_MEDICINE_ID, medicineId)
            putExtra(AlarmService.EXTRA_MEDICINE_NAME, medicineName)
            putExtra(AlarmService.EXTRA_DOSAGE, dosage)
            putExtra(AlarmService.EXTRA_REMINDER_TIME, timeStr)
            putExtra(AlarmService.EXTRA_IS_SNOOZE, false)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        scheduleExactOrFallback(context, calendar.timeInMillis, pendingIntent, "$medicineName at $timeStr")
    }

    /**
     * Schedules a one-shot snooze alarm [delayMinutes] from now.
     */
    fun scheduleSnoozeAlarm(
        context: Context,
        medicineId: Long,
        medicineName: String,
        dosage: String,
        reminderTime: String,
        delayMinutes: Int = 10
    ) {
        val triggerAtMillis = System.currentTimeMillis() + delayMinutes * 60_000L
        val requestCode = getRequestCode(medicineId, reminderTime) + SNOOZE_CODE_OFFSET

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(AlarmService.EXTRA_MEDICINE_ID, medicineId)
            putExtra(AlarmService.EXTRA_MEDICINE_NAME, medicineName)
            putExtra(AlarmService.EXTRA_DOSAGE, dosage)
            putExtra(AlarmService.EXTRA_REMINDER_TIME, reminderTime)
            putExtra(AlarmService.EXTRA_IS_SNOOZE, true)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        scheduleExactOrFallback(context, triggerAtMillis, pendingIntent, "Snooze $medicineName")
    }

    /**
     * Schedules an immediate test alarm [delaySeconds] from now so users can verify
     * alarm ringing and notifications.
     */
    fun scheduleTestAlarm(context: Context, delaySeconds: Int = 3) {
        val triggerAtMillis = System.currentTimeMillis() + delaySeconds * 1000L
        val nowTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(triggerAtMillis)

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(AlarmService.EXTRA_MEDICINE_ID, 0L)
            putExtra(AlarmService.EXTRA_MEDICINE_NAME, "Test Medicine")
            putExtra(AlarmService.EXTRA_DOSAGE, "1 tablet — Test Alarm")
            putExtra(AlarmService.EXTRA_REMINDER_TIME, nowTime)
            putExtra(AlarmService.EXTRA_IS_SNOOZE, false)
            putExtra("is_test_alarm", true)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            TEST_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        scheduleExactOrFallback(context, triggerAtMillis, pendingIntent, "Test Alarm")
    }

    private fun scheduleExactOrFallback(
        context: Context,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        label: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val showIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }

            if (canExact) {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                Log.w(TAG, "Exact alarm not permitted; using inexact alarm for $label")
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to schedule alarm for $label: ${e.message}")
        }
    }

    /**
     * Cancels all alarms for a given medicine.
     */
    fun cancelMedicineReminders(context: Context, medicine: MedicineEntity) {
        val times = medicine.reminderTimes.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (time in times) {
            val requestCode = getRequestCode(medicine.id, time)
            for (code in listOf(requestCode, requestCode + SNOOZE_CODE_OFFSET)) {
                val intent = Intent(context, ReminderReceiver::class.java)
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    code,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
                )
                if (pendingIntent != null) {
                    alarmManager.cancel(pendingIntent)
                }
            }
        }
    }

    /**
     * Restores all alarms from the database — called after device reboot,
     * app startup, or when notifications are re-enabled.
     */
    fun restoreAllReminders(context: Context, medicines: List<MedicineEntity>) {
        for (medicine in medicines) {
            scheduleMedicineReminders(context, medicine)
        }
        Log.d(TAG, "Restored reminders for ${medicines.size} medicines")
    }

    /**
     * Generates a unique request code per (medicineId, timeSlot) pair.
     */
    fun getRequestCode(medicineId: Long, timeStr: String): Int {
        val timeDigits = timeStr.replace(":", "").toIntOrNull() ?: 0
        return ((medicineId.coerceAtLeast(0L) % 10000).toInt() * 10000) + timeDigits
    }
}
