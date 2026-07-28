package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.MainViewModel

@Composable
fun CaptureWorryScreen(
    viewModel: MainViewModel,
    onWorrySaved: () -> Unit
) {
    var activeTab by remember { mutableStateOf(0) } // 0 = Text, 1 = Voice
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Park a Worry",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start
        )
        Text(
            text = "Get thoughts out of your head so you can carry on with your day.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 20.dp),
            textAlign = TextAlign.Start
        )

        // Custom segment-selector for Text vs Voice
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (activeTab == 0) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { activeTab = 0 },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Standard Text",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = if (activeTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (activeTab == 1) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { activeTab = 1 },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Voice Entry",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = if (activeTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Toggle capture container
        Box(modifier = Modifier.weight(1f).fillImgWidth()) {
            if (activeTab == 0) {
                TextCaptureLayout(onWorrySaved = { title, text ->
                    viewModel.addTextWorry(title, text)
                    focusManager.clearFocus()
                    onWorrySaved()
                })
            } else {
                VoiceCaptureLayout(viewModel = viewModel, onWorrySaved = { title, transcript ->
                    viewModel.saveVoiceWorry(title, transcript)
                    onWorrySaved()
                })
            }
        }
    }
}

fun Modifier.fillImgWidth() = this.fillMaxWidth()

@Composable
fun TextCaptureLayout(onWorrySaved: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Worry Title (e.g. Unreplied Email)") },
            placeholder = { Text("What is briefly triggering this check?") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Mind Description") },
            placeholder = { Text("Write freely. Dump everything that is weighing down your focus...") },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(12.dp),
            minLines = 6
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (errorMsg != null) {
            Text(errorMsg!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        }

        Button(
            onClick = {
                if (title.isBlank() || text.isBlank()) {
                    errorMsg = "Please supply both a title and description."
                } else {
                    onWorrySaved(title, text)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(bottom = 8.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Save Mind Worry", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
fun VoiceCaptureLayout(viewModel: MainViewModel, onWorrySaved: (String, String) -> Unit) {
    val isRecording by viewModel.isRecording.collectAsState()
    val transcript by viewModel.generatedTranscript.collectAsState()
    val isPlaying by viewModel.isPlayingAudio.collectAsState()

    var title by remember { mutableStateOf("") }
    var editableTranscript by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Sync state if AI updates transcript
    LaunchedEffect(transcript) {
        if (transcript != null) {
            editableTranscript = transcript ?: ""
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (transcript == null) {
            // Unrecorded State Design
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isRecording) "Recording Your Mind..." else "Tap to Record Sound",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isRecording) "A transcript will be auto-generated for edits." else "Talk freely about what is causing anxiety.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    // Pulse circles and Mic Button
                    Box(contentAlignment = Alignment.Center) {
                        if (isRecording) {
                            Box(
                                modifier = Modifier
                                    .size(140.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(50)
                                    )
                            )
                        }
                        FloatingActionButton(
                            onClick = {
                                if (isRecording) {
                                    val safeTitle = title.ifBlank { "Voice Entry" }
                                    viewModel.stopVoiceRecordingAndTranscribe(safeTitle)
                                } else {
                                    viewModel.startVoiceRecording()
                                }
                            },
                            containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                            modifier = Modifier.size(80.dp),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "Toggle record control button",
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // Transcript Generated State - Save with custom title and transcript editor
            Text(
                "Audio Processed successfully!",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Review Topic Title") },
                placeholder = { Text("e.g. Work Performance doubts") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Playback card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Listen to your recording", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    IconButton(
                        onClick = {
                            if (isPlaying) viewModel.stopPlayback()
                            else viewModel.playRecordedAudio()
                        },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White)
                    ) {
                        Icon(if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Text Area for Transcript Editing
            OutlinedTextField(
                value = editableTranscript,
                onValueChange = { editableTranscript = it },
                label = { Text("Edit Generated Transcript") },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(12.dp),
                minLines = 4
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.stopPlayback()
                        onWorrySaved(title.ifBlank { "Voice Entry" }, editableTranscript)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Skip AI parsing & Save")
                }
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            errorMsg = "Please designate a topic title."
                        } else {
                            viewModel.stopPlayback()
                            onWorrySaved(title, editableTranscript)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Voice Worry")
                }
            }
        }
    }
}
