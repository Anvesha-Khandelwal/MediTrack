package com.meditrack.app

import android.app.Application
import com.meditrack.app.data.MediTrackDatabase
import com.meditrack.app.data.SettingsStore
import com.meditrack.app.notification.ExpiryCheckWorker
import com.meditrack.app.notification.NotificationHelper
import com.meditrack.app.notification.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Application class for MedCycle.
 * Initialises notification channels, restores medicine alarms, and schedules the daily expiry check job.
 */
class MediTrackApp : Application() {
    val database: MediTrackDatabase by lazy { MediTrackDatabase.getInstance(this) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Create notification channels (safe to call multiple times)
        NotificationHelper.createChannel(this)
        NotificationHelper.createExpiryChannel(this)
        // Schedule the daily expiry check WorkManager job
        ExpiryCheckWorker.schedule(this)
        // Restore medicine alarms if reminders are enabled
        appScope.launch {
            try {
                if (SettingsStore(this@MediTrackApp).notificationsEnabled.first()) {
                    val medicines = database.medicineDao().getAllMedicinesList()
                    ReminderScheduler.restoreAllReminders(this@MediTrackApp, medicines)
                }
            } catch (_: Exception) {
            }
        }
    }
}
