package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MainViewModelFactory
import com.example.util.NotificationScheduler

class MainActivity : ComponentActivity() {
    private var latestIntentState = mutableStateOf<Intent?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        latestIntentState.value = intent
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationScheduler.createNotificationChannel(this)
        latestIntentState.value = intent

        val repository = (application as? WorryTimeApp)?.repository ?: run {
            // Safe fallback initialization to prevent ClassCastException crashes under test runners or unusual system states!
            val database = androidx.room.Room.databaseBuilder(
                applicationContext,
                com.example.data.local.WorryDatabase::class.java,
                "worry_time_db"
            ).fallbackToDestructiveMigration().build()
            com.example.data.repository.WorryRepository(database.worryDao())
        }

        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModelFactory(application, repository)
            )

            val showOnboarding by viewModel.showOnboarding.collectAsState()
            val user by viewModel.currentUser.collectAsState()
            val isDarkTheme by viewModel.isDarkMode.collectAsState()

            var selectedTab by remember { mutableStateOf(0) }

            // Handle incoming notification click actions
            val incomingIntent by latestIntentState
            LaunchedEffect(incomingIntent) {
                val act = incomingIntent
                if (act != null) {
                    val actionToSession = act.getBooleanExtra("navigate_to_session", false)
                    if (actionToSession) {
                        selectedTab = 4 // Switch to Worry Reflection session tab automatically!
                    }
                }
            }

            MyApplicationTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when {
                        showOnboarding -> {
                            OnboardingScreen(viewModel = viewModel)
                        }
                        user == null -> {
                            AuthScreen(viewModel = viewModel)
                        }
                        else -> {
                            // Main Application Shell
                            Scaffold(
                                bottomBar = {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 4.dp
                                    ) {
                                        NavigationBarItem(
                                            selected = selectedTab == 0,
                                            onClick = { selectedTab = 0 },
                                            icon = { Icon(Icons.Default.Dashboard, contentDescription = "Home dashboard") },
                                            label = { Text("Home") }
                                        )
                                        NavigationBarItem(
                                            selected = selectedTab == 1,
                                            onClick = { selectedTab = 1 },
                                            icon = { Icon(Icons.Default.Spa, contentDescription = "Worry Companion Chat") },
                                            label = { Text("Chat") }
                                        )
                                        NavigationBarItem(
                                            selected = selectedTab == 2,
                                            onClick = { selectedTab = 2 },
                                            icon = { Icon(Icons.Default.AddCircleOutline, contentDescription = "Park new worry") },
                                            label = { Text("Park") }
                                        )
                                        NavigationBarItem(
                                            selected = selectedTab == 3,
                                            onClick = { selectedTab = 3 },
                                            icon = { Icon(Icons.Default.Inbox, contentDescription = "WorryInbox list") },
                                            label = { Text("Inbox") }
                                        )
                                        NavigationBarItem(
                                            selected = selectedTab == 4,
                                            onClick = { selectedTab = 4 },
                                            icon = { Icon(Icons.Default.Alarm, contentDescription = "Reflection Sessions") },
                                            label = { Text("Session") }
                                        )
                                        NavigationBarItem(
                                            selected = selectedTab == 5,
                                            onClick = { selectedTab = 5 },
                                            icon = { Icon(Icons.Default.Analytics, contentDescription = "Weekly Reflection Analytics") },
                                            label = { Text("Weekly") }
                                        )
                                        NavigationBarItem(
                                            selected = selectedTab == 6,
                                            onClick = { selectedTab = 6 },
                                            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings and schedules") },
                                            label = { Text("Settings") }
                                        )
                                    }
                                }
                            ) { innerPadding ->
                                AnimatedContent(
                                    targetState = selectedTab,
                                    label = "tab_transitions",
                                    modifier = Modifier.padding(innerPadding)
                                ) { tabIndex ->
                                    when (tabIndex) {
                                        0 -> DashboardScreen(
                                            viewModel = viewModel,
                                            onNavigateToAddText = { selectedTab = 2 },
                                            onNavigateToAddVoice = { selectedTab = 2 },
                                            onNavigateToSession = { selectedTab = 4 },
                                            onNavigateToChat = { selectedTab = 1 }
                                        )
                                        1 -> WorryCompanionChatScreen(
                                            viewModel = viewModel,
                                            onNavigateToInbox = { selectedTab = 3 }
                                        )
                                        2 -> CaptureWorryScreen(
                                            viewModel = viewModel,
                                            onWorrySaved = { selectedTab = 3 } // Go to Inbox upon saving!
                                        )
                                        3 -> WorryInboxScreen(
                                            viewModel = viewModel
                                        )
                                        4 -> WorrySessionScreen(
                                            viewModel = viewModel
                                        )
                                        5 -> WeeklyReflectionScreen(
                                            viewModel = viewModel
                                        )
                                        6 -> SettingsScreen(
                                            viewModel = viewModel
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
