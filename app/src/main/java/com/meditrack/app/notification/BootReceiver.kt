package com.meditrack.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.meditrack.app.data.MediTrackDatabase
import com.meditrack.app.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restores all medicine reminder alarms after device reboot.
 * Registered in the manifest for BOOT_COMPLETED.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val enabled = SettingsStore(context).notificationsEnabled.first()
                    if (enabled) {
                        val medicines = MediTrackDatabase.getInstance(context)
                            .medicineDao()
                            .getAllMedicinesList()
                        ReminderScheduler.restoreAllReminders(context, medicines)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("BootReceiver", "Restore failed: ${e.message}")
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
