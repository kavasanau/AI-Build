package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.MainViewModel
import java.util.*

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val user by viewModel.currentUser.collectAsState()
    val isDark by viewModel.isDarkMode.collectAsState()
    val context = LocalContext.current

    var scheduledTime by remember(user) { mutableStateOf(user?.worryTime ?: "18:00") }
    var worryZone by remember(user) { mutableStateOf(user?.worryZone ?: "Living Room") }
    var sessionMins by remember(user) { mutableStateOf(user?.sessionDuration ?: 30) }
    var isMutedNotifications by remember { mutableStateOf(false) }

    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Preferences & Settings",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "Refine daily reflection schedules and security presets.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 24.dp)
        )

        // Configuration Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Reflection Rules", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))

                // Time Pick
                SettingsRow(
                    icon = Icons.Default.Schedule,
                    title = "Scheduled Worry Time",
                    subtitle = scheduledTime,
                    onClick = {
                        val cal = Calendar.getInstance()
                        TimePickerDialog(
                            context,
                            { _, h, m ->
                                val formatted = String.format("%02d:%02d", h, m)
                                scheduledTime = formatted
                                viewModel.updateUserSetting(formatted, worryZone, sessionMins)
                                feedbackMsg = "Worry Time updated to $formatted!"
                            },
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                            true
                        ).show()
                    }
                )

                // Location Pick
                SettingsRow(
                    icon = Icons.Default.LocationOn,
                    title = "Worry Zone Location",
                    subtitle = worryZone,
                    onClick = {
                        val zones = listOf("Living Room", "Balcony", "Bedroom", "Coffee Shop", "Workspace", "Garden")
                        val currentIdx = zones.indexOf(worryZone)
                        val nextIdx = (currentIdx + 1) % zones.size
                        worryZone = zones[nextIdx]
                        viewModel.updateUserSetting(scheduledTime, zones[nextIdx], sessionMins)
                        feedbackMsg = "Location set to ${zones[nextIdx]}!"
                    }
                )

                // Duration config
                SettingsRow(
                    icon = Icons.Default.HourglassEmpty,
                    title = "Default Session Duration",
                    subtitle = "$sessionMins Minutes",
                    onClick = {
                        val durationsChoice = listOf(10, 15, 30, 45)
                        val currentIdx = durationsChoice.indexOf(sessionMins)
                        val nextIdx = if (currentIdx == -1) 2 else (currentIdx + 1) % durationsChoice.size
                        val newDur = durationsChoice[nextIdx]
                        sessionMins = newDur
                        viewModel.updateUserSetting(scheduledTime, worryZone, newDur)
                        feedbackMsg = "Default duration updated to $newDur mins!"
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // System Pref Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("App Preferences", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))

                // Toggle Dark Mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Dark Mode Theme", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Switch(
                        checked = isDark,
                        onCheckedChange = { viewModel.toggleDarkMode() }
                    )
                }

                // Toggle Mute Notifications
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (isMutedNotifications) Icons.Default.NotificationsOff else Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Mute Reminder Alerts", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Switch(
                        checked = isMutedNotifications,
                        onCheckedChange = { isMutedNotifications = it }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Actions Card (Data Export & Logout)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Manage Content", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))

                // JSON Export
                SettingsRow(
                    icon = Icons.Default.Share,
                    title = "Export Worry Archive",
                    subtitle = "Share raw JSON entries log to files",
                    onClick = { viewModel.exportDataAsJson(context) }
                )

                // Sign Out
                SettingsRow(
                    icon = Icons.Default.Logout,
                    title = "Sign Out",
                    subtitle = "Securely lock current profile out",
                    onClick = { viewModel.performSignOut() }
                )

                // Account Deletion Trigger
                SettingsRow(
                    icon = Icons.Default.DeleteForever,
                    title = "Delete Secure Profile",
                    subtitle = "Irreversibly delete all worries and settings",
                    onClick = { showDeleteConfirm = true }
                )
            }
        }

        // Delete account confirmation dialog
        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text("Confirm Account Deletion") },
                text = { Text("Are you absolutely sure you want to delete your profile? This will permanently wipe all captured thoughts, voice transcriptions, and AI reflection data. This step cannot be undone.") },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteConfirm = false
                            viewModel.deleteAccount()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete Everything", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Feedback feedback notifications toast representing state updates
        if (feedbackMsg != null) {
            Snackbar(
                action = {
                    TextButton(onClick = { feedbackMsg = null }) {
                        Text("Dismiss")
                    }
                },
                modifier = Modifier.padding(top = 16.dp, bottom = 120.dp)
            ) {
                Text(feedbackMsg!!)
            }
        }
        
        Spacer(modifier = Modifier.height(120.dp))
    }
}

@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
            }
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
    }
}
