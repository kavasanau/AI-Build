package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MoodLogEntity
import com.example.data.local.MoodState
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

/**
 * Interactive mood icon selector with animated states and descriptive subtitles.
 */
@Composable
fun MoodSelector(
    selectedMood: MoodState?,
    onMoodSelected: (MoodState) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val moods = MoodState.entries

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        moods.forEach { mood ->
            val isSelected = selectedMood == mood
            val moodColor = Color(mood.colorHex)

            val animatedScale by animateFloatAsState(
                targetValue = if (isSelected) 1.08f else 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                label = "scale_${mood.name}"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .scale(animatedScale)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        color = if (isSelected) moodColor.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) moodColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onMoodSelected(mood) }
                    .padding(vertical = if (compact) 8.dp else 12.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = mood.emoji,
                        fontSize = if (compact) 22.sp else 28.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = mood.label,
                        fontSize = if (compact) 10.sp else 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) moodColor else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!compact) {
                        Text(
                            text = "${mood.score}/5",
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pre-Session Mood Check-in Card shown before starting a reflection session.
 */
@Composable
fun PreSessionMoodCard(
    selectedMood: MoodState?,
    onMoodSelected: (MoodState) -> Unit,
    noteText: String,
    onNoteChange: (String) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        brush = Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Pre-Session Mood Check-In",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "How are you feeling right now before opening your reflection container?",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            MoodSelector(
                selectedMood = selectedMood,
                onMoodSelected = onMoodSelected
            )

            selectedMood?.let { mood ->
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(mood.colorHex).copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(mood.emoji, fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${mood.label}: ${mood.description}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(mood.colorHex)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = noteText,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("What's on your mind right now? (Optional)", fontSize = 12.sp) },
                shape = RoundedCornerShape(12.dp),
                maxLines = 2,
                textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onContinue,
                enabled = selectedMood != null,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Spa, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Lock Mood & Begin Session", fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = onSkip,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text("Skip Check-In", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

/**
 * Post-Session Mood Check-out Dialog / Card shown after completing or stopping a reflection session.
 */
@Composable
fun PostSessionMoodDialog(
    preMood: MoodState,
    selectedPostMood: MoodState?,
    onPostMoodSelected: (MoodState) -> Unit,
    postNote: String,
    onPostNoteChange: (String) -> Unit,
    onSaveAndFinish: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = onSaveAndFinish,
                enabled = selectedPostMood != null,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Transformation & Finish", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Skip", color = MaterialTheme.colorScheme.secondary)
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✨", fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Session Completed!", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("Post-Session Reflection Check-Out", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Before Session Recall Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(preMood.emoji, fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pre-Session State", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                            Text("${preMood.label} (${preMood.score}/5)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "How are you feeling now after reflecting?",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(10.dp))

                MoodSelector(
                    selectedMood = selectedPostMood,
                    onMoodSelected = onPostMoodSelected,
                    compact = true
                )

                selectedPostMood?.let { post ->
                    val shiftDelta = post.score - preMood.score
                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (shiftDelta >= 0) Color(0xFF10B981).copy(alpha = 0.12f)
                        else Color(0xFFF97316).copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (shiftDelta >= 0) "🌱" else "💬", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                val shiftText = when {
                                    shiftDelta > 0 -> "+$shiftDelta Points Calmer & Lighter"
                                    shiftDelta == 0 -> "Maintained Steady Clarity"
                                    else -> "Reflections brought raw thoughts to light"
                                }
                                Text(
                                    text = shiftText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (shiftDelta >= 0) Color(0xFF059669) else Color(0xFFEA580C)
                                )
                                Text(
                                    text = "${preMood.label} ${preMood.emoji} ➔ ${post.label} ${post.emoji}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = postNote,
                    onValueChange = onPostNoteChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Add any closing thoughts or relief notes...", fontSize = 12.sp) },
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 2,
                    textStyle = LocalTextStyle.current.copy(fontSize = 12.sp)
                )
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

/**
 * A comprehensive Mood Trend Chart visualizer component displaying pre-vs-post session emotional shifts over time.
 */
@Composable
fun MoodTrendChart(
    moodLogs: List<MoodLogEntity>,
    modifier: Modifier = Modifier,
    title: String = "Reflection Mood Shifts",
    onAddSampleEntry: (() -> Unit)? = null
) {
    val completedLogs = remember(moodLogs) {
        moodLogs.filter { it.postMoodScore != null }.take(10).reversed()
    }

    val avgShift = remember(completedLogs) {
        if (completedLogs.isEmpty()) 0.0
        else completedLogs.map { (it.postMoodScore ?: 0) - it.preMoodScore }.average()
    }

    val positiveShiftCount = remember(completedLogs) {
        completedLogs.count { (it.postMoodScore ?: 0) > it.preMoodScore }
    }

    val positivePercent = remember(completedLogs) {
        if (completedLogs.isEmpty()) 100
        else ((positiveShiftCount.toFloat() / completedLogs.size) * 100).roundToInt()
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Title Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pre vs. Post Session Emotional Impact",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Stat Summary Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.12f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Avg Relief Shift", fontSize = 10.sp, color = Color(0xFF059669), fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (avgShift >= 0) "+${String.format(Locale.ENGLISH, "%.1f", avgShift)} pts"
                            else "${String.format(Locale.ENGLISH, "%.1f", avgShift)} pts",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF059669)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Calm Success Rate", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$positivePercent%",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Sessions Logged", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${completedLogs.size}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color(0xFFF97316), CircleShape)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Pre-Session (Before)", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)

                Spacer(modifier = Modifier.width(16.dp))

                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color(0xFF10B981), CircleShape)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Post-Session (After)", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Chart Canvas
            if (completedLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📊", fontSize = 24.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Complete your first reflection session to visualize mood shifts.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .padding(vertical = 8.dp)
                ) {
                    val preLineColor = Color(0xFFF97316)
                    val postLineColor = Color(0xFF10B981)
                    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height
                        val paddingLeft = 32.dp.toPx()
                        val paddingRight = 16.dp.toPx()
                        val paddingTop = 12.dp.toPx()
                        val paddingBottom = 28.dp.toPx()

                        val chartWidth = width - paddingLeft - paddingRight
                        val chartHeight = height - paddingTop - paddingBottom

                        // Draw Y-Axis Scale Lines (1 to 5)
                        for (level in 1..5) {
                            val y = paddingTop + chartHeight - ((level - 1) / 4f) * chartHeight
                            drawLine(
                                color = gridColor,
                                start = Offset(paddingLeft, y),
                                end = Offset(width - paddingRight, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val n = completedLogs.size
                        val stepX = if (n > 1) chartWidth / (n - 1) else chartWidth / 2f

                        val prePoints = mutableListOf<Offset>()
                        val postPoints = mutableListOf<Offset>()

                        completedLogs.forEachIndexed { i, log ->
                            val x = if (n > 1) paddingLeft + (i * stepX) else paddingLeft + (chartWidth / 2f)
                            val preY = paddingTop + chartHeight - ((log.preMoodScore - 1) / 4f) * chartHeight
                            val postScore = log.postMoodScore ?: log.preMoodScore
                            val postY = paddingTop + chartHeight - ((postScore - 1) / 4f) * chartHeight

                            prePoints.add(Offset(x, preY))
                            postPoints.add(Offset(x, postY))
                        }

                        // Draw Area Shade between Pre and Post
                        if (prePoints.size > 1) {
                            val fillPath = Path().apply {
                                moveTo(prePoints.first().x, prePoints.first().y)
                                for (i in 1 until prePoints.size) {
                                    lineTo(prePoints[i].x, prePoints[i].y)
                                }
                                for (i in postPoints.indices.reversed()) {
                                    lineTo(postPoints[i].x, postPoints[i].y)
                                }
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        postLineColor.copy(alpha = 0.25f),
                                        preLineColor.copy(alpha = 0.15f)
                                    )
                                )
                            )
                        }

                        // Draw Connecting Vertical Delta Lines for each session
                        for (i in prePoints.indices) {
                            val preP = prePoints[i]
                            val postP = postPoints[i]
                            drawLine(
                                color = Color(0xFF6366F1).copy(alpha = 0.4f),
                                start = preP,
                                end = postP,
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Draw Pre-Session Line
                        if (prePoints.size > 1) {
                            val prePath = Path().apply {
                                moveTo(prePoints.first().x, prePoints.first().y)
                                for (i in 1 until prePoints.size) {
                                    val p0 = prePoints[i - 1]
                                    val p1 = prePoints[i]
                                    val controlX = (p0.x + p1.x) / 2f
                                    cubicTo(controlX, p0.y, controlX, p1.y, p1.x, p1.y)
                                }
                            }
                            drawPath(
                                path = prePath,
                                color = preLineColor,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        // Draw Post-Session Line
                        if (postPoints.size > 1) {
                            val postPath = Path().apply {
                                moveTo(postPoints.first().x, postPoints.first().y)
                                for (i in 1 until postPoints.size) {
                                    val p0 = postPoints[i - 1]
                                    val p1 = postPoints[i]
                                    val controlX = (p0.x + p1.x) / 2f
                                    cubicTo(controlX, p0.y, controlX, p1.y, p1.x, p1.y)
                                }
                            }
                            drawPath(
                                path = postPath,
                                color = postLineColor,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        // Draw Dots
                        prePoints.forEach { pt ->
                            drawCircle(color = Color.White, radius = 5.dp.toPx(), center = pt)
                            drawCircle(color = preLineColor, radius = 4.dp.toPx(), center = pt)
                        }
                        postPoints.forEach { pt ->
                            drawCircle(color = Color.White, radius = 5.dp.toPx(), center = pt)
                            drawCircle(color = postLineColor, radius = 4.dp.toPx(), center = pt)
                        }
                    }

                    // Y-Axis Score Labels on Left
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(bottom = 22.dp, top = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("✨ 5", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                        Text("😌 4", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                        Text("😐 3", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                        Text("😟 2", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                        Text("😰 1", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                    }

                    // X-Axis Session Day Labels on Bottom
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 36.dp, end = 16.dp)
                            .align(Alignment.BottomCenter),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        completedLogs.forEachIndexed { idx, log ->
                            val dateLabel = SimpleDateFormat("E", Locale.ENGLISH).format(Date(log.timestamp))
                            Text(
                                text = dateLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Recent Session Transitions Breakdown
            Text(
                text = "Recent Session Progress",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                completedLogs.take(4).reversed().forEach { log ->
                    val pre = MoodState.fromScore(log.preMoodScore)
                    val post = MoodState.fromScore(log.postMoodScore ?: log.preMoodScore)
                    val delta = (log.postMoodScore ?: log.preMoodScore) - log.preMoodScore
                    val dateFormatted = SimpleDateFormat("MMM d, h:mm a", Locale.ENGLISH).format(Date(log.timestamp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dateFormatted,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${pre.emoji} ${pre.label}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${post.emoji} ${post.label}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(post.colorHex))
                                }
                                if (!log.postMoodNote.isNullOrBlank()) {
                                    Text(
                                        text = "\"${log.postMoodNote}\"",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Delta Badge
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (delta > 0) Color(0xFF10B981).copy(alpha = 0.15f)
                                else if (delta == 0) MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                else Color(0xFFF97316).copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = if (delta > 0) "+$delta pts" else if (delta == 0) "Steady" else "$delta pts",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (delta > 0) Color(0xFF059669) else if (delta == 0) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFEA580C),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
