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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

enum class BreathingPattern(
    val title: String,
    val subtitle: String,
    val inhaleSec: Int,
    val holdInSec: Int,
    val exhaleSec: Int,
    val holdOutSec: Int,
    val description: String
) {
    BOX_BREATHING(
        title = "Box Breathing",
        subtitle = "4 • 4 • 4 • 4",
        inhaleSec = 4,
        holdInSec = 4,
        exhaleSec = 4,
        holdOutSec = 4,
        description = "Equal-ratio rhythm used to lower cortisol, clear brain fog, and regain emotional control."
    ),
    RELAX_4_7_8(
        title = "4-7-8 Relax",
        subtitle = "4 • 7 • 8",
        inhaleSec = 4,
        holdInSec = 7,
        exhaleSec = 8,
        holdOutSec = 0,
        description = "Natural nervous system tranquilizer with an extended exhale to release rapid heart rate."
    ),
    CALM_4_6(
        title = "4-6 Grounding",
        subtitle = "4 • 6",
        inhaleSec = 4,
        holdInSec = 0,
        exhaleSec = 6,
        holdOutSec = 0,
        description = "Gentle flow that signals physical safety to the brain before examining distressing thoughts."
    )
}

enum class BreathPhase(val label: String, val cue: String) {
    READY("Get Ready", "Find a comfortable posture and drop your shoulders..."),
    INHALE("Inhale", "Breathe in deeply through your nose, expanding your belly..."),
    HOLD_IN("Hold", "Hold gently. Relax your jaw, face, and collarbones..."),
    EXHALE("Exhale", "Release slowly through your mouth, letting tension melt away..."),
    HOLD_OUT("Rest", "Rest in the quiet stillness before the next wave...")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuidedBreathingExercise(
    modifier: Modifier = Modifier,
    onCompleteOrDismiss: () -> Unit = {},
    actionButtonText: String = "Proceed to Worry Session"
) {
    var selectedPattern by remember { mutableStateOf(BreathingPattern.BOX_BREATHING) }
    var currentPhase by remember { mutableStateOf(BreathPhase.READY) }
    var phaseSecondsRemaining by remember { mutableStateOf(3) }
    var phaseTotalSeconds by remember { mutableStateOf(3) }
    var currentCycle by remember { mutableStateOf(1) }
    val targetCycles = 4
    var isRunning by remember { mutableStateOf(true) }
    var isCompleted by remember { mutableStateOf(false) }

    // Breathing loop coroutine
    LaunchedEffect(selectedPattern, isRunning) {
        if (!isRunning) return@LaunchedEffect

        // Initial 3-second preparation phase
        currentPhase = BreathPhase.READY
        phaseTotalSeconds = 3
        for (sec in 3 downTo 1) {
            phaseSecondsRemaining = sec
            delay(1000)
            if (!isActive || !isRunning) return@LaunchedEffect
        }

        while (isActive && isRunning && currentCycle <= targetCycles) {
            // 1. INHALE
            currentPhase = BreathPhase.INHALE
            phaseTotalSeconds = selectedPattern.inhaleSec
            for (sec in selectedPattern.inhaleSec downTo 1) {
                phaseSecondsRemaining = sec
                delay(1000)
                if (!isActive || !isRunning) return@LaunchedEffect
            }

            // 2. HOLD IN (if > 0)
            if (selectedPattern.holdInSec > 0) {
                currentPhase = BreathPhase.HOLD_IN
                phaseTotalSeconds = selectedPattern.holdInSec
                for (sec in selectedPattern.holdInSec downTo 1) {
                    phaseSecondsRemaining = sec
                    delay(1000)
                    if (!isActive || !isRunning) return@LaunchedEffect
                }
            }

            // 3. EXHALE
            currentPhase = BreathPhase.EXHALE
            phaseTotalSeconds = selectedPattern.exhaleSec
            for (sec in selectedPattern.exhaleSec downTo 1) {
                phaseSecondsRemaining = sec
                delay(1000)
                if (!isActive || !isRunning) return@LaunchedEffect
            }

            // 4. HOLD OUT (if > 0)
            if (selectedPattern.holdOutSec > 0) {
                currentPhase = BreathPhase.HOLD_OUT
                phaseTotalSeconds = selectedPattern.holdOutSec
                for (sec in selectedPattern.holdOutSec downTo 1) {
                    phaseSecondsRemaining = sec
                    delay(1000)
                    if (!isActive || !isRunning) return@LaunchedEffect
                }
            }

            if (currentCycle < targetCycles) {
                currentCycle++
            } else {
                isCompleted = true
                isRunning = false
                break
            }
        }
    }

    // Target animation scale for the breathing circle
    val targetScale = when (currentPhase) {
        BreathPhase.READY -> 0.75f
        BreathPhase.INHALE -> 1.15f
        BreathPhase.HOLD_IN -> 1.15f
        BreathPhase.EXHALE -> 0.65f
        BreathPhase.HOLD_OUT -> 0.65f
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(
            durationMillis = when (currentPhase) {
                BreathPhase.INHALE -> selectedPattern.inhaleSec * 1000
                BreathPhase.EXHALE -> selectedPattern.exhaleSec * 1000
                else -> 800
            },
            easing = FastOutSlowInEasing
        ),
        label = "breath_scale"
    )

    // Pulsing aura animation
    val infiniteTransition = rememberInfiniteTransition(label = "breathing_aura")
    val auraAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_alpha"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header with badge and close/skip button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Spa,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Grounding Warm-Up",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                TextButton(
                    onClick = onCompleteOrDismiss,
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(
                        text = if (isCompleted) "Done" else "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Pattern Selector Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BreathingPattern.values().forEach { pattern ->
                    val isSelected = pattern == selectedPattern
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (selectedPattern != pattern) {
                                selectedPattern = pattern
                                currentCycle = 1
                                isCompleted = false
                                isRunning = true
                            }
                        },
                        label = {
                            Text(
                                text = pattern.title,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Central Animated Breathing Sphere
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                // Background radial glow
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2, size.height / 2)
                    val baseRadius = (size.minDimension / 2) * animatedScale

                    // Outer soft ripple
                    drawCircle(
                        color = Color(0xFF689F38).copy(alpha = auraAlpha * 0.35f),
                        radius = baseRadius * 1.18f,
                        center = center
                    )
                    // Mid glow
                    drawCircle(
                        color = Color(0xFF26A69A).copy(alpha = auraAlpha * 0.45f),
                        radius = baseRadius * 1.06f,
                        center = center
                    )
                }

                // Main breathing orb with gradient
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.tertiary
                val surfaceColor = MaterialTheme.colorScheme.surface

                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .scale(animatedScale)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.85f),
                                    secondaryColor.copy(alpha = 0.95f)
                                )
                            )
                        )
                        .border(
                            width = 2.dp,
                            color = Color.White.copy(alpha = 0.4f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AnimatedContent(
                            targetState = currentPhase,
                            label = "phase_text",
                            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) }
                        ) { phase ->
                            Text(
                                text = if (isCompleted) "Calm & Centered ✨" else phase.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (!isCompleted) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$phaseSecondsRemaining",
                                fontSize = 38.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Guided Somatic Cue Text
            AnimatedContent(
                targetState = if (isCompleted) "Your mind and body are now settled in the present moment. You are safe, grounded, and ready to examine your thoughts with clarity." else currentPhase.cue,
                label = "cue_text",
                transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(200)) }
            ) { cueText ->
                Text(
                    text = cueText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .heightIn(min = 44.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Cycle indicators and pause/restart controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cycle indicator dots
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (i in 1..targetCycles) {
                        val isDoneOrCurrent = i <= currentCycle || isCompleted
                        Box(
                            modifier = Modifier
                                .size(if (i == currentCycle && !isCompleted) 10.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDoneOrCurrent) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isCompleted) "Completed" else "Cycle $currentCycle of $targetCycles",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Pause / Play / Restart controls
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = {
                            if (isCompleted) {
                                currentCycle = 1
                                isCompleted = false
                                isRunning = true
                            } else {
                                isRunning = !isRunning
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isCompleted) Icons.Default.Replay
                            else if (isRunning) Icons.Default.Pause
                            else Icons.Default.PlayArrow,
                            contentDescription = "Toggle breathing",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Main Call-to-Action Button
            Button(
                onClick = onCompleteOrDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (isCompleted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.SelfImprovement,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isCompleted) actionButtonText else "I'm Centered • $actionButtonText",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}
