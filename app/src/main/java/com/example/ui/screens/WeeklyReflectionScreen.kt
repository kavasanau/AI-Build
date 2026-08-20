package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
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
import com.example.data.local.WeeklyInsightEntity
import com.example.ui.components.MoodSelector
import com.example.ui.components.MoodTrendChart
import com.example.ui.viewmodel.MainViewModel

@Composable
fun WeeklyReflectionScreen(viewModel: MainViewModel) {
    val weeklyInsights by viewModel.weeklyInsights.collectAsState()
    val worries by viewModel.rawWorries.collectAsState()
    val moodLogs by viewModel.moodLogs.collectAsState()

    var showManualLogDialog by remember { mutableStateOf(false) }
    var manualPreMood by remember { mutableStateOf<MoodState?>(MoodState.ANXIOUS) }
    var manualPostMood by remember { mutableStateOf<MoodState?>(MoodState.CALM) }
    var manualNote by remember { mutableStateOf("") }

    val total = worries.size
    val resolved = worries.count { it.status == "Resolved" }
    val unresolved = total - resolved
    
    // Count of worries that never materialized (user ticked unchecked or checked!)
    val didNotMaterialize = worries.count { !it.materialized }
    val percentageNotMaterialized = if (total > 0) (didNotMaterialize * 100) / total else 100

    val currentInsight = weeklyInsights.firstOrNull()

    // Emotion distribution metrics calculations
    val categoryCounts = remember(worries) {
        val groups = worries.groupBy { it.category ?: "Other" }
        groups.mapValues { it.value.size }
    }

    if (showManualLogDialog) {
        AlertDialog(
            onDismissRequest = { showManualLogDialog = false },
            title = {
                Text("Log Reflection Mood Check", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("1. Pre-Session Feeling:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    MoodSelector(
                        selectedMood = manualPreMood,
                        onMoodSelected = { manualPreMood = it },
                        compact = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("2. Post-Session Feeling:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    MoodSelector(
                        selectedMood = manualPostMood,
                        onMoodSelected = { manualPostMood = it },
                        compact = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = manualNote,
                        onValueChange = { manualNote = it },
                        placeholder = { Text("Optional reflections note...", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        maxLines = 2,
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pre = manualPreMood
                        val post = manualPostMood
                        if (pre != null && post != null) {
                            viewModel.recordManualMoodEntry(
                                preMood = pre,
                                postMood = post,
                                durationMinutes = 20,
                                postNote = manualNote.ifBlank { null }
                            )
                            manualNote = ""
                            showManualLogDialog = false
                        }
                    },
                    enabled = manualPreMood != null && manualPostMood != null,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Save Mood Check")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualLogDialog = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(18.dp)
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Weekly Reflection",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = { showManualLogDialog = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Log Mood", modifier = Modifier.size(18.dp))
                }
                Button(
                    onClick = { viewModel.triggerWeeklyReflection() },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Analyze", fontSize = 11.sp, color = Color.White)
                }
            }
        }

        Text(
            text = "Track emotional shifts, cognitive patterns, and relief trends over time.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 18.dp),
            textAlign = TextAlign.Start
        )

        // Mood Trend Chart Component with Pre vs Post shifts
        MoodTrendChart(
            moodLogs = moodLogs,
            title = "Emotional Shifts & Calming Trends",
            modifier = Modifier.padding(bottom = 20.dp)
        )

        // Metrics Row Block
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                MetricCard(title = "Total Recorded", value = "$total", color = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
                MetricCard(title = "Resolved Worries", value = "$resolved", color = Color(0xFF10B981))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                MetricCard(title = "Unresolved Lot", value = "$unresolved", color = MaterialTheme.colorScheme.error)
            }
            Column(modifier = Modifier.weight(1f)) {
                MetricCard(title = "Skeptical %", value = "$percentageNotMaterialized%", color = MaterialTheme.colorScheme.tertiary)
            }
        }

        // Percentage materialized stat banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("📈", fontSize = 24.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Weekly Insight: $percentageNotMaterialized% of worries recorded this week never materialized or became real problems.",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        }

        // Top Worry Categories progress bar lists
        Text(
            "Primary Concerns Categories",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (categoryCounts.isEmpty()) {
                    Text("Capture worries with categories to chart distribution.", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                } else {
                    categoryCounts.forEach { (cat, count) ->
                        val max = categoryCounts.values.maxOrNull() ?: 1
                        val percentage = count.toFloat() / max.toFloat()

                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("$count worries", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            LinearProgressIndicator(
                                progress = { percentage },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 8.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }
        }

        // AI analytical Summary block
        Text(
            "AI Recurring Theme Insights",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                if (currentInsight == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "Tap 'Analyze' above to have Gemini synthesize your insights.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                } else {
                    Text(
                        text = "Top Reflection Emotion: ${currentInsight.topEmotion}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Recurring Themes Detected:\n${currentInsight.recurringThemes}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = currentInsight.aiWeeklySummary,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}
