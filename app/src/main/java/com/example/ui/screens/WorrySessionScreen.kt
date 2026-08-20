package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MoodState
import com.example.ui.components.GuidedBreathingExercise
import com.example.ui.components.MoodSelector
import com.example.ui.components.MoodTrendChart
import com.example.ui.components.PostSessionMoodDialog
import com.example.ui.viewmodel.MainViewModel

@Composable
fun WorrySessionScreen(viewModel: MainViewModel) {
    val timerActive by viewModel.sessionTimerActive.collectAsState()
    val timeRemaining by viewModel.sessionTimeRemaining.collectAsState()
    val totalDuration by viewModel.sessionTotalDuration.collectAsState()
    val worries by viewModel.rawWorries.collectAsState()
    val aiSummary by viewModel.sessionSummary.collectAsState()
    val moodLogs by viewModel.moodLogs.collectAsState()

    val showPostSessionMoodPrompt by viewModel.showPostSessionMoodPrompt.collectAsState()
    val activePreMood by viewModel.activeSessionPreMood.collectAsState()
    val completedSessionMoodShift by viewModel.completedSessionMoodShift.collectAsState()

    var showPreSessionBreathing by remember { mutableStateOf(false) }
    var showActiveBreathingModal by remember { mutableStateOf(false) }

    // Pre-session mood state selection
    var selectedPreMood by remember { mutableStateOf<MoodState?>(MoodState.STRESSED) }
    var preMoodNote by remember { mutableStateOf("") }

    // Post-session mood state selection inside dialog
    var selectedPostMood by remember { mutableStateOf<MoodState?>(MoodState.CALM) }
    var postMoodNote by remember { mutableStateOf("") }

    val pendingWorries = remember(worries) {
        worries.filter { it.status == "New" || it.status == "Reviewed" }
    }

    val minutes = timeRemaining / 60
    val seconds = timeRemaining % 60
    val formattedTime = String.format("%02d:%02d", minutes, seconds)

    var selectedDuration by remember { mutableStateOf(30) } // Default 30 min choice
    val durations = listOf(10, 15, 30, 45)

    // Post-Session Mood Check-Out Dialog
    if (showPostSessionMoodPrompt) {
        val pre = activePreMood ?: MoodState.STRESSED
        PostSessionMoodDialog(
            preMood = pre,
            selectedPostMood = selectedPostMood,
            onPostMoodSelected = { selectedPostMood = it },
            postNote = postMoodNote,
            onPostNoteChange = { postMoodNote = it },
            onSaveAndFinish = {
                selectedPostMood?.let { post ->
                    viewModel.recordPostSessionMood(post, postMoodNote.ifBlank { null })
                    postMoodNote = ""
                }
            },
            onDismiss = { viewModel.dismissPostSessionMoodPrompt() }
        )
    }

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
            text = "Reflection Session",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start
        )
        Text(
            text = "Check in with your mood, ground your mind, and process worries during your dedicated window.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 16.dp),
            textAlign = TextAlign.Start
        )

        // Completed Session Mood Shift Banner Celebration
        completedSessionMoodShift?.let { shift ->
            val pre = MoodState.fromScore(shift.preMoodScore)
            val post = MoodState.fromScore(shift.postMoodScore ?: shift.preMoodScore)
            val delta = (shift.postMoodScore ?: shift.preMoodScore) - shift.preMoodScore

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🌱", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Session Transformation Recorded!",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        IconButton(
                            onClick = { viewModel.dismissCompletedSessionMoodShift() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${pre.emoji} ${pre.label}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${post.emoji} ${post.label}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(post.colorHex))
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (delta > 0) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = if (delta > 0) "+$delta Calmness Boost" else "Grounded",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!timerActive) {
            if (showPreSessionBreathing) {
                // Pre-session guided breathing warm-up
                GuidedBreathingExercise(
                    onCompleteOrDismiss = {
                        showPreSessionBreathing = false
                        viewModel.startWorrySession(
                            durationMinutes = selectedDuration,
                            preMood = selectedPreMood,
                            preNote = preMoodNote.ifBlank { null }
                        )
                    },
                    actionButtonText = "Begin $selectedDuration-Min Session"
                )
                Spacer(modifier = Modifier.height(24.dp))
            } else {
                // Pre-Session Emotional State Check-In Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "1. Pre-Session Mood Check-In",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "How are you feeling right now before reflection?",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Interactive Icon Mood Selector
                        MoodSelector(
                            selectedMood = selectedPreMood,
                            onMoodSelected = { selectedPreMood = it }
                        )

                        selectedPreMood?.let { mood ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(mood.colorHex).copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(mood.emoji, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${mood.label}: ${mood.description}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(mood.colorHex)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = preMoodNote,
                            onValueChange = { preMoodNote = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("What is triggering your thoughts right now? (Optional)", fontSize = 12.sp) },
                            shape = RoundedCornerShape(10.dp),
                            maxLines = 2,
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Grounding Warm-up Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    onClick = { showPreSessionBreathing = true }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Spa,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pre-Session Grounding Breath",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Regulate somatic tension before opening worries.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        FilledTonalButton(
                            onClick = { showPreSessionBreathing = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Breathe", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Duration Selector & Start Button Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    "2. Session Duration",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    "How many minutes of dedicated reflection?",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Selection buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            durations.forEach { mins ->
                                val active = selectedDuration == mins
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(
                                            width = 1.dp,
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .background(
                                            color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedDuration = mins }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                viewModel.startWorrySession(
                                    durationMinutes = selectedDuration,
                                    preMood = selectedPreMood,
                                    preNote = preMoodNote.ifBlank { null }
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Start $selectedDuration-Min Reflection", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // CountDown Screen
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Pre-Mood Indicator during active session
                    activePreMood?.let { pre ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(pre.colorHex).copy(alpha = 0.15f),
                            modifier = Modifier.padding(bottom = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Starting Mood: ${pre.emoji} ${pre.label}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(pre.colorHex))
                            }
                        }
                    }

                    // Big round clock
                    Box(
                        modifier = Modifier
                            .size(150.dp)
                            .border(width = 6.dp, color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.background, shape = RoundedCornerShape(50)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formattedTime,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Reflection Session Active",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Take things slow. Focus on resolving or letting go.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showActiveBreathingModal = !showActiveBreathingModal },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Spa, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (showActiveBreathingModal) "Hide Breath" else "Reset Breath", fontSize = 12.sp)
                        }

                        Button(
                            onClick = { viewModel.stopWorrySession() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("End & Check Out", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (showActiveBreathingModal) {
                Spacer(modifier = Modifier.height(16.dp))
                GuidedBreathingExercise(
                    onCompleteOrDismiss = { showActiveBreathingModal = false },
                    actionButtonText = "Resume Reflections"
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // AI Daily Summary Container
            Text(
                "AI Synthesized Summary of Today",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (aiSummary == "Analyzing today's worries...") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Analyzing active worry factors...")
                        }
                    } else {
                        Text(
                            text = aiSummary ?: "No active worry summary.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Concerns list inside active session
            Text(
                text = "Today's Active Worries (${pendingWorries.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )

            if (pendingWorries.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "You have processed all of today's worries. Rest in quiet gratitude.",
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.padding(top = 10.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pendingWorries.forEach { worry ->
                        WorryCardItem(worry = worry, viewModel = viewModel)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Mood Trend Chart Section
        MoodTrendChart(
            moodLogs = moodLogs,
            title = "Emotional Shift Trends"
        )

        Spacer(modifier = Modifier.height(32.dp))
    }
}


