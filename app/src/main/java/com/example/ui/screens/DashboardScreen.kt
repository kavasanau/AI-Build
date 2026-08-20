package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardVoice
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WorryEntity
import com.example.data.local.WorryScheduleEntity
import com.example.ui.viewmodel.MainViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    onNavigateToAddText: () -> Unit,
    onNavigateToAddVoice: () -> Unit,
    onNavigateToSession: () -> Unit,
    onNavigateToChat: () -> Unit = {}
) {
    val user by viewModel.currentUser.collectAsState()
    val worries by viewModel.rawWorries.collectAsState()
    val todaySchedule by viewModel.todaySchedule.collectAsState()
    var showQuickAddMenu by remember { mutableStateOf(false) }

    // Dynamic greeting based on time of day
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 0..11 -> "Good Morning"
            in 12..17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    // Calculations for totals today
    val todayStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }.timeInMillis
    }
    val todayWorries = worries.filter { it.createdAt >= todayStart }
    val totalCaptured = todayWorries.size
    val reviewed = todayWorries.count { it.status == "Reviewed" || it.status == "Resolved" }
    val pending = todayWorries.count { it.status == "New" }

    // Emotion Snapshot calculation
    val dominantEmotion = remember(worries) {
        val activeEmotions = worries.mapNotNull { it.emotion }
            .filter { it != "Analyzing..." && it != "Analyzing" }
        if (activeEmotions.isEmpty()) "Serene"
        else activeEmotions.groupBy { it }.maxByOrNull { it.value.size }?.key ?: "Serene"
    }

    // Retrieve daily AI Insight or generate offline representation
    val dailyInsight = remember(worries) {
        val textList = worries.map { it.title.lowercase() }
        when {
            textList.any { it.contains("money") || it.contains("finance") } ->
                "Most concerns today relate to stabilizing future finances and budgets. Remember that taking proactive planning steps minimizes overthinking."
            textList.any { it.contains("work") || it.contains("boss") || it.contains("career") } ->
                "Today’s overthinking revolves mostly around career situations. Setting clear boundaries tonight between office and home will give you deep emotional relief."
            textList.isNotEmpty() ->
                "You are actively externalizing your thoughts today. Grouping them on Worry Time helps train your brain to filter transient and non-actionable anxieties."
            else ->
                "Your mind is nicely clear today. Use this peaceful space to establish mindful breathing loops and ground your focus on current activities."
        }
    }

    Scaffold(
        floatingActionButton = {
            Box(contentAlignment = Alignment.BottomEnd) {
                if (showQuickAddMenu) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(bottom = 70.dp)
                    ) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                showQuickAddMenu = false
                                onNavigateToAddVoice()
                            },
                            icon = { Icon(Icons.Default.KeyboardVoice, contentDescription = null) },
                            text = { Text("Record Voice") },
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = Color.White
                        )
                        ExtendedFloatingActionButton(
                            onClick = {
                                showQuickAddMenu = false
                                onNavigateToAddText()
                            },
                            icon = { Icon(Icons.Default.PostAdd, contentDescription = null) },
                            text = { Text("Write Worry") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    }
                }
                FloatingActionButton(
                    onClick = { showQuickAddMenu = !showQuickAddMenu },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Quick Add option menu",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // User Header Greeting
            Text(
                text = "$greeting, ${user?.name ?: "Sarah"}",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            
            Text(
                text = "Welcome to your judgment-free mental sanctuary",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 2.dp, bottom = 24.dp)
            )

            // Today's Worry Count Dashboard Block
            Text(
                text = "Today's Parking Lot",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(title = "Captured", value = "$totalCaptured", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
                MetricCard(title = "Reviewed", value = "$reviewed", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.tertiary)
                MetricCard(title = "Pending", value = "$pending", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.secondary)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Today's Scheduled Worry Time Banner
            val currentSlot = todaySchedule?.timeSlot ?: user?.worryTime ?: "18:00"
            val currentZone = todaySchedule?.worryZone ?: user?.worryZone ?: "Living Room"
            val isEnabledToday = todaySchedule?.isEnabled ?: true
            val currentDayName = remember { java.text.SimpleDateFormat("EEEE", java.util.Locale.ENGLISH).format(java.util.Date()) }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isEnabledToday) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                color = if (isEnabledToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isEnabledToday) Icons.Default.Schedule else Icons.Default.TimerOff,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnabledToday) "Today's Worry Time ($currentDayName)" else "No Worry Time Today ($currentDayName)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isEnabledToday) "$currentSlot • $currentZone (${todaySchedule?.durationMinutes ?: 30} mins)"
                            else "Parked worries will defer to next scheduled session",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (isEnabledToday) {
                        FilledTonalButton(
                            onClick = onNavigateToSession,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Start", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Quick Worry Session trigger Banner
            if (pending > 0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    onClick = onNavigateToSession
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "Ready for Reflection?",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "You have $pending pending concerns to process.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Button(
                            onClick = onNavigateToSession,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Start Now", fontSize = 11.sp, color = Color.White)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // Worry Companion Chat Banner
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                onClick = onNavigateToChat
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Spa,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Worry Companion 🌿",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Overthinking right now? Chat to reframe thoughts, do 5-4-3-2-1 grounding, or park a worry.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            lineHeight = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    FilledIconButton(
                        onClick = onNavigateToChat,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forum,
                            contentDescription = "Open Companion Chat",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Emotion Snapshot Card
            Text(
                text = "Mind Snapshot",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .background(
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(50)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = getEmojiForEmotion(dominantEmotion),
                            fontSize = 32.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = "Dominant Mind State: $dominantEmotion",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = getGuidanceForEmotion(dominantEmotion),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // AI Daily Insight Card
            Text(
                text = "AI Wisdom Insight",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "Spark of Insight 💡",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = dailyInsight,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

@Composable
fun MetricCard(title: String, value: String, modifier: Modifier = Modifier, color: Color) {
    Card(
        modifier = modifierHeight(modifier, 90.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

fun modifierHeight(mod: Modifier, dp: androidx.compose.ui.unit.Dp) = mod.height(dp)

fun getEmojiForEmotion(emotion: String): String = when (emotion.lowercase()) {
    "anxious", "anxiety" -> "😰"
    "fear", "fearful" -> "😨"
    "stress", "stressed" -> "🤯"
    "frustration", "frustrated" -> "😤"
    "sadness", "sad" -> "😢"
    "hope", "hopeful" -> "🌱"
    "optimism", "optimistic" -> "☀️"
    "confusion", "confused" -> "🌀"
    else -> "🧘‍♂️"
}

fun getGuidanceForEmotion(emotion: String): String = when (emotion.lowercase()) {
    "anxious", "anxiety" -> "Anxiety thrives on future uncertainties. Ground yourself in what is real and true in this unique moment."
    "fear", "fearful" -> "Fear is a message, not a mandate. Focus onto facts over scary forecast assumptions."
    "stress", "stressed" -> "Deep, deliberate breaths can stabilize raw system stress. Slow your pace and take step-by-step actions."
    "frustration", "frustrated" -> "Frustration signals a boundary conflict. Focus on adjusting controls or mindful accepting variables."
    "sadness", "sad" -> "Acknowledge feelings without judgment. Give yourself gentle grace, rest, and warm presence."
    "hope", "hopeful" -> "Keep breathing! Hope creates a brilliant emotional runway which lightens other recurring worries."
    "optimism", "optimistic" -> "Fabulous energy! Let this confidence carry over during scheduled reflection steps."
    "confusion", "confused" -> "Clarity emerges slowly when thoughts settle. Park them now and review them together."
    else -> "Your mind is currently serene, grounded, and ready for presence."
}
