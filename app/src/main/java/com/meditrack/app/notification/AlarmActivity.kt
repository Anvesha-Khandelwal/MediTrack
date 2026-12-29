package com.meditrack.app.notification

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.meditrack.app.ui.theme.MediTrackTheme
import com.meditrack.app.ui.theme.OnTeal
import com.meditrack.app.ui.theme.TealDark
import com.meditrack.app.ui.theme.TealLight
import com.meditrack.app.ui.theme.TealPrimary

/**
 * Full-screen alarm alert shown when a medicine dose time arrives.
 * Appears over the lock screen and lets the user Take Now, Snooze (10 min), or Dismiss.
 */
class AlarmActivity : ComponentActivity() {

    private val handledReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenFlags()

        ContextCompat.registerReceiver(
            this,
            handledReceiver,
            IntentFilter(AlarmActionReceiver.ACTION_ALARM_HANDLED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val medicineId = intent.getLongExtra(AlarmService.EXTRA_MEDICINE_ID, -1L)
        val medicineName = intent.getStringExtra(AlarmService.EXTRA_MEDICINE_NAME) ?: "Medicine"
        val dosage = intent.getStringExtra(AlarmService.EXTRA_DOSAGE) ?: ""
        val reminderTime = intent.getStringExtra(AlarmService.EXTRA_REMINDER_TIME) ?: ""
        val notificationId = intent.getIntExtra(AlarmService.EXTRA_NOTIFICATION_ID, 1001)
        val isSnooze = intent.getBooleanExtra(AlarmService.EXTRA_IS_SNOOZE, false)

        setContent {
            MediTrackTheme {
                AlarmAlertScreen(
                    medicineName = medicineName,
                    dosage = dosage,
                    reminderTime = reminderTime,
                    isSnooze = isSnooze,
                    onTakeNow = {
                        sendAlarmAction(
                            AlarmActionReceiver.ACTION_TAKE,
                            medicineId, medicineName, dosage, reminderTime, notificationId
                        )
                        finish()
                    },
                    onSnooze = {
                        sendAlarmAction(
                            AlarmActionReceiver.ACTION_SNOOZE,
                            medicineId, medicineName, dosage, reminderTime, notificationId
                        )
                        finish()
                    },
                    onDismiss = {
                        sendAlarmAction(
                            AlarmActionReceiver.ACTION_DISMISS,
                            medicineId, medicineName, dosage, reminderTime, notificationId
                        )
                        finish()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(handledReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    private fun configureLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun sendAlarmAction(
        action: String,
        medicineId: Long,
        medicineName: String,
        dosage: String,
        reminderTime: String,
        notificationId: Int
    ) {
        val actionIntent = Intent(this, AlarmActionReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmService.EXTRA_MEDICINE_ID, medicineId)
            putExtra(AlarmService.EXTRA_MEDICINE_NAME, medicineName)
            putExtra(AlarmService.EXTRA_DOSAGE, dosage)
            putExtra(AlarmService.EXTRA_REMINDER_TIME, reminderTime)
            putExtra(AlarmService.EXTRA_NOTIFICATION_ID, notificationId)
        }
        sendBroadcast(actionIntent)
    }
}

@Composable
private fun AlarmAlertScreen(
    medicineName: String,
    dosage: String,
    reminderTime: String,
    isSnooze: Boolean,
    onTakeNow: () -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(TealDark, TealPrimary)
                )
            )
            .padding(horizontal = 24.dp, vertical = 48.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top badge
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.16f)
            ) {
                Text(
                    text = if (isSnooze) "SNOOZED MEDICINE REMINDER" else "TIME FOR YOUR MEDICINE",
                    color = OnTeal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            // Center medicine details & pulsing alarm icon
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(120.dp)
                        .scale(pulseScale)
                        .background(Color.White.copy(alpha = 0.16f), CircleShape)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(88.dp)
                            .background(Color.White, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Alarm,
                            contentDescription = "Medicine Alarm",
                            tint = TealPrimary,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = medicineName,
                    color = OnTeal,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                if (dosage.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = dosage,
                        color = TealLight.copy(alpha = 0.95f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }

                if (reminderTime.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Scheduled at $reminderTime",
                        color = OnTeal.copy(alpha = 0.85f),
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom action buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onTakeNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = TealDark
                    )
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Take Now",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                        brush = SolidColor(Color.White.copy(alpha = 0.6f))
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OnTeal)
                ) {
                    Icon(Icons.Filled.Snooze, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Snooze ${AlarmActionReceiver.SNOOZE_MINUTES} min",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = null,
                        tint = OnTeal.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Dismiss",
                        color = OnTeal.copy(alpha = 0.85f),
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}
