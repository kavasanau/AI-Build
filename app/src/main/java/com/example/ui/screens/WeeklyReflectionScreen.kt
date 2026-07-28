package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.WeeklyInsightEntity
import com.example.ui.viewmodel.MainViewModel

@Composable
fun WeeklyReflectionScreen(viewModel: MainViewModel) {
    val weeklyInsights by viewModel.weeklyInsights.collectAsState()
    val worries by viewModel.rawWorries.collectAsState()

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
            Button(
                onClick = { viewModel.triggerWeeklyReflection() },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Analyze Work", fontSize = 11.sp, color = Color.White)
            }
        }

        Text(
            text = "Track cognitive patterns and emotional progress over the past week.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 20.dp),
            textAlign = TextAlign.Start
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

        // Custom drawing Canvas: Emotional Trend line chart
        Text(
            "Emotional Trend (Past 7 Days)",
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
                .height(180.dp)
                .padding(bottom = 24.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height

                    // Draw subtle grid axes
                    drawLine(
                        color = Color.LightGray.copy(alpha = 0.5f),
                        start = Offset(0f, height),
                        end = Offset(width, height),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = Color.LightGray.copy(alpha = 0.5f),
                        start = Offset(0f, 0f),
                        end = Offset(0f, height),
                        strokeWidth = 2f
                    )

                    // Draw emotional peaks representation path
                    val path = Path().apply {
                        moveTo(0f, height * 0.7f)
                        quadraticTo(width * 0.25f, height * 0.3f, width * 0.5f, height * 0.5f)
                        quadraticTo(width * 0.75f, height * 0.1f, width, height * 0.8f)
                    }
                    drawPath(
                        path = path,
                        color = Color(0xFF60A5FA), // Soft beautiful light blue line
                        style = Stroke(width = 4f)
                    )

                    // Draw baseline dots
                    drawCircle(color = Color(0xFF1E40AF), radius = 6f, center = Offset(width * 0.5f, height * 0.5f))
                    drawCircle(color = Color(0xFF10B981), radius = 6f, center = Offset(width, height * 0.8f))
                }
                
                // Overlay text tags on bottom
                Text(
                    "Mon          Tue          Wed          Thu          Fri          Sat          Sun",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.align(Alignment.BottomCenter)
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
                            "Tap 'Analyze Work' above to have Gemini synthesize your insights.",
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
