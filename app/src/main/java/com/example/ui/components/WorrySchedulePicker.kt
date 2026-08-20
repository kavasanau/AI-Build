package com.example.ui.components

import android.app.TimePickerDialog
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WorryScheduleEntity
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorrySchedulePicker(
    schedules: List<WorryScheduleEntity>,
    onScheduleUpdated: (WorryScheduleEntity) -> Unit,
    onApplyToAllDays: (timeSlot: String, zone: String, duration: Int) -> Unit,
    onApplyToWeekdays: (timeSlot: String, zone: String, duration: Int) -> Unit,
    onApplyToWeekends: (timeSlot: String, zone: String, duration: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val todayName = remember { SimpleDateFormat("EEEE", Locale.ENGLISH).format(Date()) }

    val daysOrder = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    // Sort or fill schedules for all 7 days
    val orderedSchedules = remember(schedules) {
        daysOrder.mapIndexed { index, day ->
            schedules.find { it.dayOfWeek.equals(day, ignoreCase = true) } ?: WorryScheduleEntity(
                scheduleId = "temp_${day.lowercase()}",
                userId = "",
                dayOfWeek = day,
                dayOrder = index + 1,
                timeSlot = "18:00",
                worryZone = "Living Room",
                durationMinutes = 30,
                isEnabled = true,
                reminderMinutesBefore = 5
            )
        }
    }

    var selectedDay by remember(todayName) {
        mutableStateOf(orderedSchedules.find { it.dayOfWeek.equals(todayName, ignoreCase = true) }?.dayOfWeek ?: "Monday")
    }

    val activeSchedule = remember(orderedSchedules, selectedDay) {
        orderedSchedules.find { it.dayOfWeek.equals(selectedDay, ignoreCase = true) } ?: orderedSchedules.first()
    }

    var showBatchActionMenu by remember { mutableStateOf(false) }
    var snackbarMessage by remember { mutableStateOf<String?>(null) }

    val zonesList = listOf("Living Room", "Balcony", "Workspace", "Garden", "Quiet Study", "Bedroom")
    val durationsList = listOf(10, 15, 20, 30, 45)
    val reminderOptions = listOf(0 to "At start", 5 to "5m before", 10 to "10m before", 15 to "15m before")

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header: Title & Quick Template Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Daily Worry Time Schedule",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Set dedicated reflection slots for each day of the week",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box {
                    IconButton(onClick = { showBatchActionMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Schedule actions",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    DropdownMenu(
                        expanded = showBatchActionMenu,
                        onDismissRequest = { showBatchActionMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Apply ${activeSchedule.dayOfWeek}'s time to all days") },
                            leadingIcon = { Icon(Icons.Default.CopyAll, contentDescription = null) },
                            onClick = {
                                showBatchActionMenu = false
                                onApplyToAllDays(activeSchedule.timeSlot, activeSchedule.worryZone, activeSchedule.durationMinutes)
                                snackbarMessage = "Applied ${activeSchedule.timeSlot} to all 7 days"
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Apply to Weekdays (Mon-Fri)") },
                            leadingIcon = { Icon(Icons.Default.WorkOutline, contentDescription = null) },
                            onClick = {
                                showBatchActionMenu = false
                                onApplyToWeekdays(activeSchedule.timeSlot, activeSchedule.worryZone, activeSchedule.durationMinutes)
                                snackbarMessage = "Applied to Monday – Friday"
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Apply to Weekends (Sat-Sun)") },
                            leadingIcon = { Icon(Icons.Default.Weekend, contentDescription = null) },
                            onClick = {
                                showBatchActionMenu = false
                                onApplyToWeekends(activeSchedule.timeSlot, activeSchedule.worryZone, activeSchedule.durationMinutes)
                                snackbarMessage = "Applied to Saturday & Sunday"
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Preset: Evening Wind-Down (18:30)") },
                            leadingIcon = { Icon(Icons.Default.NightsStay, contentDescription = null) },
                            onClick = {
                                showBatchActionMenu = false
                                onApplyToAllDays("18:30", "Living Room", 30)
                                snackbarMessage = "Applied Evening Wind-Down preset"
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Preset: Afternoon Reset (14:00)") },
                            leadingIcon = { Icon(Icons.Default.WbSunny, contentDescription = null) },
                            onClick = {
                                showBatchActionMenu = false
                                onApplyToAllDays("14:00", "Balcony", 20)
                                snackbarMessage = "Applied Afternoon Reset preset"
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 7-Day Selector Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                orderedSchedules.forEach { schedule ->
                    val isSelected = schedule.dayOfWeek.equals(selectedDay, ignoreCase = true)
                    val isToday = schedule.dayOfWeek.equals(todayName, ignoreCase = true)
                    val dayShort = schedule.dayOfWeek.take(3)

                    val bgColor = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        !schedule.isEnabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val textColor = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        !schedule.isEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .clickable { selectedDay = schedule.dayOfWeek }
                            .padding(vertical = 8.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = dayShort,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                            color = textColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (schedule.isEnabled) schedule.timeSlot else "Off",
                            fontSize = 9.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = textColor.copy(alpha = if (schedule.isEnabled) 0.9f else 0.5f),
                            textAlign = TextAlign.Center
                        )
                        if (isToday) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Active Day Configuration Surface
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Day title and Enabled toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = activeSchedule.dayOfWeek,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (activeSchedule.dayOfWeek.equals(todayName, ignoreCase = true)) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "TODAY",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (activeSchedule.isEnabled) "Active" else "Off",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (activeSchedule.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = activeSchedule.isEnabled,
                                onCheckedChange = { checked ->
                                    onScheduleUpdated(activeSchedule.copy(isEnabled = checked))
                                }
                            )
                        }
                    }

                    if (activeSchedule.isEnabled) {
                        Spacer(modifier = Modifier.height(14.dp))

                        // Time Slot Selector
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable {
                                    val parts = activeSchedule.timeSlot.split(":")
                                    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 18
                                    val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            val formatted = String.format("%02d:%02d", h, m)
                                            onScheduleUpdated(activeSchedule.copy(timeSlot = formatted))
                                        },
                                        hour,
                                        min,
                                        true
                                    ).show()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Worry Time Slot",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = activeSchedule.timeSlot,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = {
                                    val parts = activeSchedule.timeSlot.split(":")
                                    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 18
                                    val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            val formatted = String.format("%02d:%02d", h, m)
                                            onScheduleUpdated(activeSchedule.copy(timeSlot = formatted))
                                        },
                                        hour,
                                        min,
                                        true
                                    ).show()
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Change", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Worry Zone Location Chips
                        Text(
                            text = "Worry Zone (Dedicated Space)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(zonesList) { zone ->
                                val isSelected = zone.equals(activeSchedule.worryZone, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onScheduleUpdated(activeSchedule.copy(worryZone = zone)) },
                                    label = { Text(zone, fontSize = 11.sp) },
                                    leadingIcon = if (isSelected) {
                                        { Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Duration Chips
                        Text(
                            text = "Session Duration",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            durationsList.forEach { mins ->
                                val isSelected = activeSchedule.durationMinutes == mins
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onScheduleUpdated(activeSchedule.copy(durationMinutes = mins)) },
                                    label = { Text("${mins}m", fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Reminder Notice Options
                        Text(
                            text = "Advance Reminder Notice",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            reminderOptions.forEach { (mins, label) ->
                                val isSelected = activeSchedule.reminderMinutesBefore == mins
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onScheduleUpdated(activeSchedule.copy(reminderMinutesBefore = mins)) },
                                    label = { Text(label, fontSize = 10.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        // When day is toggled off
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No Worry Time scheduled for ${activeSchedule.dayOfWeek}. Parked worries will be deferred until the next active session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            if (snackbarMessage != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "✓ $snackbarMessage",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TextButton(
                            onClick = { snackbarMessage = null },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("OK", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
