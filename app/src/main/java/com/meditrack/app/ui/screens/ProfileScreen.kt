package com.meditrack.app.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.meditrack.app.notification.ReminderScheduler
import com.meditrack.app.ui.components.MediCard
import com.meditrack.app.ui.theme.*
import com.meditrack.app.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: SettingsViewModel,
    onOpenHospitalWaste: () -> Unit = {}
) {
    val displayName by viewModel.displayName.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
    val alarmSoundEnabled by viewModel.alarmSoundEnabled.collectAsState()
    val message by viewModel.message.collectAsState()
    val context = LocalContext.current

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    var nameInput by remember(displayName) { mutableStateOf(displayName) }

    // Show toast on messages
    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearMessage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhite)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        // Profile header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFFE0F2F1),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = null,
                        tint = TealPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = if (displayName.isNotBlank()) displayName else "Welcome to MediTrack",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnWhite
                )
                Text(
                    text = "Manage your profile and preferences",
                    fontSize = 13.sp,
                    color = MediumGray
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Display name section
        Text("Display Name", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MediumGray)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            label = { Text("Your name") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { viewModel.updateDisplayName(nameInput.trim()) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
        ) {
            Text("Save Name")
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Notification & Alarm settings
        MediCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Notifications, contentDescription = null, tint = TealPrimary)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Medicine Reminders", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = OnWhite)
                    Text(
                        "Enable notifications for dose reminders",
                        fontSize = 13.sp,
                        color = MediumGray
                    )
                }
                Switch(
                    checked = notificationsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.setNotificationsEnabled(context, enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = WhiteBackground,
                        checkedTrackColor = TealPrimary
                    )
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = LightGray)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Alarm, contentDescription = null, tint = TealPrimary)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Alarm Sound & Full-Screen Alert", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = OnWhite)
                    Text(
                        "Ring an alarm & wake screen when dose time comes",
                        fontSize = 12.sp,
                        color = MediumGray
                    )
                }
                Switch(
                    checked = alarmSoundEnabled,
                    enabled = notificationsEnabled,
                    onCheckedChange = { viewModel.setAlarmSoundEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = WhiteBackground,
                        checkedTrackColor = TealPrimary
                    )
                )
            }

            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(
                    onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("Grant notification permission to receive alerts", color = ErrorRed, fontSize = 13.sp)
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                if (!alarmManager.canScheduleExactAlarms()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Allow exact alarms in Settings for on-time alerts", color = AmberWarning, fontSize = 13.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        ReminderScheduler.scheduleTestAlarm(context, delaySeconds = 3)
                        Toast.makeText(context, "Test alarm & notification in 3 seconds…", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(18.dp), tint = TealPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Test Alarm & Notification (3s)", color = TealPrimary, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Expiry warning threshold
        val expiryWarningDays by viewModel.expiryWarningDays.collectAsState()
        MediCard {
            Text("Expiry Warning Threshold", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = OnWhite)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Alert me $expiryWarningDays days before a medicine expires",
                fontSize = 13.sp,
                color = MediumGray
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(7, 14, 30, 60).forEach { days ->
                    FilterChip(
                        selected = expiryWarningDays == days,
                        onClick = { viewModel.setExpiryWarningDays(days) },
                        label = { Text("${days}d") }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Hospital waste management shortcut
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenHospitalWaste() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A237E)),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.LocalHospital,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Hospital Waste Management",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "WHO colour-coded categories, treatment technologies,\nsafety protocols & regulatory framework",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HospitalBadge("6 Waste Types")
                        HospitalBadge("7 Technologies")
                        HospitalBadge("NHS + WHO")
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    Icons.Filled.ArrowForwardIos,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.70f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // About section
        MediCard {
            Text("About MedCycle", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = OnWhite)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "MedCycle helps you track your household medicine inventory, monitor expiry dates, " +
                       "and find safe disposal guidance. All data is stored locally on your device.",
                fontSize = 14.sp,
                color = MediumGray
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = MediumGray, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Version 2.0", fontSize = 13.sp, color = MediumGray)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Note: Reminder delivery is best-effort. Android battery optimization " +
                       "may delay notifications on some devices.",
                fontSize = 12.sp,
                color = MediumGray
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "MedCycle does not provide medical advice. Always consult your healthcare provider.",
                fontSize = 12.sp,
                color = MediumGray
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun HospitalBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.18f)
    ) {
        Text(
            label,
            fontSize = 10.sp,
            color = Color.White,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
