package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.data.local.WorryEntity
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorryInboxScreen(
    viewModel: MainViewModel
) {
    val worries by viewModel.filteredWorries.collectAsState()
    val rawList by viewModel.rawWorries.collectAsState()
    
    val search by viewModel.searchQuery.collectAsState()
    val activeStatus by viewModel.filterStatus.collectAsState()
    val activeEmotion by viewModel.filterEmotion.collectAsState()

    var showFilters by remember { mutableStateOf(false) }

    val emotions = listOf("All", "Anxiety", "Fear", "Stress", "Frustration", "Sadness", "Hope", "Optimism", "Confusion")
    val statuses = listOf("All", "New", "Reviewed", "Action Planned", "Resolved")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Worry Inbox",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            IconButton(
                onClick = { showFilters = !showFilters },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (showFilters) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                )
            ) {
                Icon(Icons.Default.FilterList, contentDescription = "Toggle filtering bar")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search bar
        OutlinedTextField(
            value = search,
            onValueChange = { viewModel.searchQuery.value = it },
            placeholder = { Text("Search parked worries...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = null)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        // Staggered Filters Drawer using AnimatedVisibility
        AnimatedVisibility(
            visible = showFilters,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                // Status Segment Filter
                Text("Status Filter:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                LazyRow(
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(statuses) { status ->
                        val active = activeStatus.lowercase() == status.lowercase()
                        FilterChip(
                            selected = active,
                            onClick = { viewModel.filterStatus.value = status },
                            label = { Text(status, fontSize = 11.sp) }
                        )
                    }
                }

                // Emotion Segment Filter
                Text("Emotion Tag Filter:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                LazyRow(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(emotions) { emo ->
                        val active = activeEmotion.lowercase() == emo.lowercase()
                        FilterChip(
                            selected = active,
                            onClick = { viewModel.filterEmotion.value = emo },
                            label = { Text(emo, fontSize = 11.sp) }
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (worries.isEmpty()) {
            // Empty State
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🕊️", fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No worries match your requirements.",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Keep parking overthinking thoughts as they crop up throughout the day.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp)
                    )
                }
            }
        } else {
            // Active Worries List
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(worries) { worry ->
                    WorryCardItem(worry = worry, viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorryCardItem(worry: WorryEntity, viewModel: MainViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val formatter = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }
    val formattedDate = remember { formatter.format(Date(worry.createdAt)) }

    val statusColor = when (worry.status.lowercase()) {
        "new" -> MaterialTheme.colorScheme.primary
        "reviewed" -> MaterialTheme.colorScheme.tertiary
        "action planned" -> MaterialTheme.colorScheme.secondary
        "resolved" -> Color(0xFF10B981) // Crisp Emerald Green
        else -> MaterialTheme.colorScheme.outline
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top Row (Title + Status Badge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = worry.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                
                // Status Pill
                Box(
                    modifier = Modifier
                        .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = worry.status,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            // Sub-info Row (Date + Emotion Badge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formattedDate,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
                
                if (worry.emotion != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = getEmojiForEmotion(worry.emotion!!),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        Text(
                            text = worry.emotion!!,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Condensed Preview Text if collapsed
            if (!expanded) {
                Text(
                    text = worry.text,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    maxLines = 2,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            // Expanded view displaying AI cognitive insights
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Original Thought Log:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = worry.text,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                    )

                    // AI Cognitive insights blocks
                    if (worry.emotion == "Analyzing...") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Gemini is currently analyzing your worry...", fontSize = 12.sp)
                        }
                    } else {
                        // Category & Root Cause
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            SuggestionChip(
                                onClick = {},
                                label = { Text("Category: ${worry.category ?: "Unspecified"}", fontSize = 11.sp) }
                            )
                            if (worry.cognitiveDistortion != null) {
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text("Distortion: ${worry.cognitiveDistortion!!}", fontSize = 11.sp) }
                                )
                            }
                        }

                        if (worry.rootCause != null) {
                            Text(
                                text = "Root Cause Analysis (Underlying Fear):",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = worry.rootCause!!,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                            )
                        }

                        if (worry.reflectionQuestions != null) {
                            Text(
                                text = "Self-Reflection Questions:",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = worry.reflectionQuestions!!,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
                                lineHeight = 18.sp
                            )
                        }

                        // Action plan or Acceptance strategies
                        if (worry.isActionable == true && worry.actionPlan != null) {
                            Text(
                                text = "Actionable Wellness steps:",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = Color(0xFF10B981)
                            )
                            Text(
                                text = worry.actionPlan!!,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
                                lineHeight = 18.sp
                            )
                        } else if (worry.isActionable == false && worry.acceptanceStrategy != null) {
                            Text(
                                text = "Acceptance Strategy Reminders:",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = worry.acceptanceStrategy!!,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
                                lineHeight = 18.sp
                            )
                        }
                    }

                    // Checklist to track if worry materialized
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Checkbox(
                            checked = worry.materialized,
                            onCheckedChange = { viewModel.updateWorryMaterialized(worry.worryId, it) }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Did this worry actually materialize? (Track accuracy)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Buttons workflow to Let It Go, Take Action, or Review Later
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { viewModel.resolveWorry(worry.worryId) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Let It Go", fontSize = 11.sp, color = Color.White)
                        }
                        Button(
                            onClick = { viewModel.updateActionPlan(worry.worryId, "Action Planned") },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Take Action", fontSize = 11.sp, color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { viewModel.updateActionPlan(worry.worryId, "Reviewed") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Review Later", fontSize = 11.sp)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Quick Delete Option
                    TextButton(
                        onClick = { viewModel.deleteWorry(worry) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Delete Worry Entry", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
