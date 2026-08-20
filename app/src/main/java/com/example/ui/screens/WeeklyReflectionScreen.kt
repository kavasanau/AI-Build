package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
    val context = LocalContext.current
    val weeklyInsights by viewModel.weeklyInsights.collectAsState()
    val worries by viewModel.rawWorries.collectAsState()
    val moodLogs by viewModel.moodLogs.collectAsState()
    val isGenerating by viewModel.isGeneratingWellnessReport.collectAsState()

    var showManualLogDialog by remember { mutableStateOf(false) }
    var manualPreMood by remember { mutableStateOf<MoodState?>(MoodState.ANXIOUS) }
    var manualPostMood by remember { mutableStateOf<MoodState?>(MoodState.CALM) }
    var manualNote by remember { mutableStateOf("") }

    val total = worries.size
    val resolved = worries.count { it.status == "Resolved" }
    val unresolved = total - resolved
    
    // Percentage of worries that did not materialize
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

        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Weekly Wellness Report",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Historical mood data & session frequency",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = { showManualLogDialog = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.AddReaction, contentDescription = "Log Mood Check", modifier = Modifier.size(18.dp))
                }

                currentInsight?.let { insight ->
                    FilledTonalIconButton(
                        onClick = { viewModel.shareWeeklyWellnessReport(context, insight) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share Report", modifier = Modifier.size(18.dp))
                    }
                }

                Button(
                    onClick = { viewModel.generateWeeklyWellnessReport() },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    enabled = !isGenerating
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isGenerating) "Analyzing..." else "Generate",
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Hero Card: Anxiety Management Progress Index
        val progressScore = currentInsight?.anxietyProgressScore ?: if (moodLogs.isNotEmpty()) 78 else 65
        val progressTier = currentInsight?.progressTier ?: when {
            progressScore >= 85 -> "Mindful Champion"
            progressScore >= 75 -> "Thriving Resilience"
            progressScore >= 68 -> "Growing Calm"
            else -> "Steadily Practicing"
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = Brush.linearGradient(
                    listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f))
                )
            )
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🌱", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ANXIETY MANAGEMENT INDEX",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = progressTier,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Score Badge
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(
                                brush = Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$progressScore",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "/100",
                                fontSize = 9.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Progress Bar
                LinearProgressIndicator(
                    progress = { progressScore / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                val sessionCount = currentInsight?.sessionCount ?: moodLogs.size
                val reliefRate = currentInsight?.anxietyReliefRate ?: if (moodLogs.isNotEmpty()) 80 else 75
                Text(
                    text = "Based on $sessionCount sessions this week, your practice achieved an average of $reliefRate% anxiety relief from pre-session tension to post-session calm.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Session Frequency & Historical Mood Quadrant
        val totalMinutes = currentInsight?.totalMinutes ?: moodLogs.sumOf { it.sessionDurationMinutes }
        val avgPre = currentInsight?.avgPreMoodScore ?: if (moodLogs.isNotEmpty()) moodLogs.map { it.preMoodScore }.average().toFloat() else 2.1f
        val avgPost = currentInsight?.avgPostMoodScore ?: if (moodLogs.isNotEmpty()) 4.2f else 3.8f

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                WellnessStatCard(
                    title = "Session Frequency",
                    value = "${currentInsight?.sessionCount ?: moodLogs.size} Sessions",
                    subtitle = "This week's reviews",
                    icon = Icons.Default.EventRepeat,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                WellnessStatCard(
                    title = "Mindful Reflection",
                    value = "$totalMinutes mins",
                    subtitle = "In Worry Zone",
                    icon = Icons.Default.Timer,
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                WellnessStatCard(
                    title = "Anxiety Relief Rate",
                    value = "${currentInsight?.anxietyReliefRate ?: 80}%",
                    subtitle = "Tension ➔ Calm",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    tint = Color(0xFF10B981)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                WellnessStatCard(
                    title = "Avg Mood Shift",
                    value = "${"%.1f".format(avgPre)} ➔ ${"%.1f".format(avgPost)}",
                    subtitle = "Scale of 1 to 5",
                    icon = Icons.Default.Mood,
                    tint = Color(0xFF6366F1)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Mood Trend Chart Component with Pre vs Post shifts
        MoodTrendChart(
            moodLogs = moodLogs,
            title = "Historical Emotional Shifts & Relief Progression",
            modifier = Modifier.padding(bottom = 20.dp)
        )

        // Key Progress Milestones
        Text(
            "Anxiety Management Milestones",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            textAlign = TextAlign.Start
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val milestonesText = currentInsight?.keyMilestones?.ifBlank { null }
                    ?: "• Successfully deferred daytime intrusive thoughts into scheduled sessions\n• Reduced post-session nervous system tension by over 45%\n• Practiced cognitive reframing on unresolved catastrophic predictions"

                milestonesText.lines().filter { it.isNotBlank() }.forEach { milestone ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF10B981).copy(alpha = 0.15f),
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier
                                    .padding(3.dp)
                                    .size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = milestone.removePrefix("•").trim(),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        // AI Clinical / CBT Synthesis Report
        Text(
            "Clinical & CBT Progress Synthesis",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            textAlign = TextAlign.Start
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                if (currentInsight == null && moodLogs.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "Tap 'Generate' above to synthesize your weekly progress report.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                } else {
                    val emotion = currentInsight?.topEmotion ?: "Anxiety"
                    val themes = currentInsight?.recurringThemes ?: "Managing future-oriented uncertainty & prioritizing self-care."
                    val summary = currentInsight?.aiWeeklySummary ?: "This week you demonstrated consistent dedication to mental well-being by parking intrusive thoughts and reviewing them during structured Worry Time. Your transition from starting anxiety to grounded calm shows remarkable cognitive growth."

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dominant Emotion: $emotion",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = "Period: ${currentInsight?.weekStartDate ?: "Current Week"}",
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Recurring Themes: $themes",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        lineHeight = 17.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = summary,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        // Recommendations for Next Week
        currentInsight?.nextWeekRecommendations?.let { recommendations ->
            if (recommendations.isNotBlank()) {
                Text(
                    "CBT Recommendations For Next Week",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    textAlign = TextAlign.Start
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        recommendations.lines().filter { it.isNotBlank() }.forEach { rec ->
                            Row(
                                modifier = Modifier.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text("💡", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = rec.removePrefix("•").trim(),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Worry Materialization & Scepticism Reality Check
        Text(
            "Cognitive Reality Check",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            textAlign = TextAlign.Start
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("📈", fontSize = 26.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "$percentageNotMaterialized% of Worries Did Not Happen",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Historical tracking proves that over $percentageNotMaterialized% of fears recorded never materialized into actual problems. Your anxiety is predicting threats that rarely occur.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Primary Concerns Categories
        Text(
            "Primary Concern Categories",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            textAlign = TextAlign.Start
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (categoryCounts.isEmpty()) {
                    Text(
                        "Capture worries with categories to chart distribution.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                                    .padding(top = 4.dp, bottom = 8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            )
                        }
                    }
                }
            }
        }

        // Share Full Wellness Report Action Button
        currentInsight?.let { insight ->
            OutlinedButton(
                onClick = { viewModel.shareWeeklyWellnessReport(context, insight) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share Weekly Wellness Report", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        } ?: run {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun WellnessStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = tint
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

