package com.meditrack.app.notification

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * Foreground service that plays the alarm ringtone and vibration when a medicine dose is due.
 * Shows a high-priority ongoing notification with Take / Snooze / Dismiss actions and a
 * full-screen intent to open [AlarmActivity] on locked or sleeping devices.
 */
class AlarmService : Service() {

    companion object {
        private const val TAG = "AlarmService"
        private const val AUTO_TIMEOUT_MS = 90_000L

        const val EXTRA_MEDICINE_ID = "medicine_id"
        const val EXTRA_MEDICINE_NAME = "medicine_name"
        const val EXTRA_DOSAGE = "dosage"
        const val EXTRA_REMINDER_TIME = "reminder_time"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val EXTRA_IS_SNOOZE = "is_snooze"
    }

    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private var timeoutRunnable: Runnable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val medicineId = intent?.getLongExtra(EXTRA_MEDICINE_ID, -1L) ?: -1L
        val medicineName = intent?.getStringExtra(EXTRA_MEDICINE_NAME) ?: "Medicine"
        val dosage = intent?.getStringExtra(EXTRA_DOSAGE) ?: ""
        val reminderTime = intent?.getStringExtra(EXTRA_REMINDER_TIME) ?: ""
        val notificationId = intent?.getIntExtra(EXTRA_NOTIFICATION_ID, 1001) ?: 1001
        val isSnooze = intent?.getBooleanExtra(EXTRA_IS_SNOOZE, false) ?: false

        val notification = NotificationHelper.buildReminderNotification(
            context = this,
            notificationId = notificationId,
            medicineId = medicineId,
            medicineName = medicineName,
            dosage = dosage,
            reminderTime = reminderTime,
            isAlarmRinging = true,
            isSnooze = isSnooze
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(notificationId, notification)
        }

        startAlarmSound()
        startVibration()
        scheduleAutoTimeout(notificationId, medicineId, medicineName, dosage, reminderTime, isSnooze)

        return START_NOT_STICKY
    }

    private fun startAlarmSound() {
        stopAlarmSound()
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmService, alarmUri)
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "MediaPlayer failed, trying Ringtone fallback: ${e.message}")
            stopAlarmSound()
            try {
                fallbackRingtone = RingtoneManager.getRingtone(this, alarmUri)?.apply {
                    audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        isLooping = true
                    }
                    play()
                }
            } catch (re: Exception) {
                Log.e(TAG, "Ringtone fallback also failed: ${re.message}")
            }
        }
    }

    private fun startVibration() {
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 600, 400, 600, 800)
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start vibration: ${e.message}")
        }
    }

    private fun scheduleAutoTimeout(
        notificationId: Int,
        medicineId: Long,
        medicineName: String,
        dosage: String,
        reminderTime: String,
        isSnooze: Boolean
    ) {
        timeoutRunnable?.let { handler.removeCallbacks(it) }
        val runnable = Runnable {
            // Stop ringing after 90s, but leave a standard reminder notification so the user still sees it
            stopSelf()
            NotificationHelper.showReminder(
                context = applicationContext,
                notificationId = notificationId,
                medicineId = medicineId,
                medicineName = medicineName,
                dosage = dosage,
                reminderTime = reminderTime,
                isSnooze = isSnooze
            )
        }
        timeoutRunnable = runnable
        handler.postDelayed(runnable, AUTO_TIMEOUT_MS)
    }

    private fun stopAlarmSound() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
        try {
            fallbackRingtone?.stop()
        } catch (_: Exception) {
        } finally {
            fallbackRingtone = null
        }
    }

    private fun stopVibration() {
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        } finally {
            vibrator = null
        }
    }

    override fun onDestroy() {
        timeoutRunnable?.let { handler.removeCallbacks(it) }
        stopAlarmSound()
        stopVibration()
        super.onDestroy()
    }
}
