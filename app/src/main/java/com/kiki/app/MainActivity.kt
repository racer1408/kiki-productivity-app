package com.kiki.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiki.app.data.local.UserSettings
import com.kiki.app.ui.assistant.KikiAssistantScreen
import com.kiki.app.ui.assistant.KikiAssistantViewModel
import com.kiki.app.ui.components.KikiLoadingScreen
import com.kiki.app.ui.components.KikiPastelBackdrop
import com.kiki.app.ui.dashboard.DashboardScreen
import com.kiki.app.ui.dashboard.DashboardViewModel
import com.kiki.app.ui.handwriting.HandwritingScreen
import com.kiki.app.ui.handwriting.HandwritingViewModel
import com.kiki.app.ui.settings.SettingsScreen
import com.kiki.app.ui.settings.SettingsViewModel
import com.kiki.app.ui.theme.KikiTheme
import com.kiki.app.ui.theme.LocalKikiColors
import com.kiki.app.ui.timer.TimerScreen
import com.kiki.app.ui.timer.TimerViewModel
import com.kiki.app.ui.timer.formatSeconds
import com.kiki.app.ui.todo.TodoScreen
import com.kiki.app.ui.todo.TodoViewModel
import kotlinx.coroutines.delay

enum class KikiDestination(val label: String, val icon: ImageVector) {
    DASHBOARD("Home", Icons.Rounded.Home),
    TODO("Tasks", Icons.Rounded.CheckCircle),
    HANDWRITING("Notes", Icons.Rounded.Draw),
    TIMER("Focus", Icons.Rounded.Timer),
    ASSISTANT("Kiki", Icons.Rounded.AutoAwesome),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as KikiApplication).container

        setContent {
            val settings by container.settingsDataStore.settingsFlow
                .collectAsStateWithLifecycle(initialValue = UserSettings())

            var showSplash by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(550)
                showSplash = false
            }

            KikiTheme(themeMode = settings.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    KikiAppRoot(container = container)

                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        KikiLoadingScreen()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KikiAppRoot(container: AppContainer) {
    val application = LocalContext.current.applicationContext as KikiApplication
    val context = LocalContext.current

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val dashboardVm: DashboardViewModel = viewModel(
        factory = DashboardViewModel.Factory(container.repository, container.settingsDataStore)
    )
    val todoVm: TodoViewModel = viewModel(
        factory = TodoViewModel.Factory(
            container.repository,
            container.settingsDataStore,
            container.reminderScheduler
        )
    )
    val timerVm: TimerViewModel = viewModel(
        factory = TimerViewModel.Factory(
            container.repository,
            container.settingsDataStore,
            container.reminderScheduler
        )
    )
    val handwritingVm: HandwritingViewModel = viewModel(
        factory = HandwritingViewModel.Factory(
            application,
            container.repository,
            container.settingsDataStore
        )
    )
    val assistantVm: KikiAssistantViewModel = viewModel(
        factory = KikiAssistantViewModel.Factory(
            container.repository,
            container.settingsDataStore,
            container.reminderScheduler
        )
    )
    val settingsVm: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            application,
            container.repository,
            container.settingsDataStore
        )
    )

    val timerState by timerVm.uiState.collectAsStateWithLifecycle()
    var currentDest by remember { mutableStateOf(KikiDestination.DASHBOARD) }
    val kiki = LocalKikiColors.current

    val primaryTabs = remember {
        listOf(
            KikiDestination.DASHBOARD,
            KikiDestination.TODO,
            KikiDestination.HANDWRITING,
            KikiDestination.TIMER,
            KikiDestination.ASSISTANT
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth in 600.dp..959.dp
        val isLaptop = maxWidth >= 960.dp
        val showTwoColumnNotes = maxWidth >= 720.dp &&
            (currentDest == KikiDestination.TODO || currentDest == KikiDestination.HANDWRITING)

        val contentBlock: @Composable (Modifier) -> Unit = { contentModifier ->
            if (showTwoColumnNotes) {
                // Separate Column for Handwritten Notes alongside To-Do List on Tablet & Laptop
                Row(
                    modifier = contentModifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        TodoScreen(
                            viewModel = todoVm,
                            onOpenHandwritingWithSelection = { selectedIds ->
                                handwritingVm.setSelectedTaskIds(selectedIds)
                            }
                        )
                    }
                    VerticalDivider(color = kiki.subtleBorder)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        HandwritingScreen(viewModel = handwritingVm)
                    }
                }
            } else {
                Box(
                    modifier = contentModifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val constrained = if (isTablet || isLaptop) {
                        Modifier.widthIn(max = 760.dp)
                    } else {
                        Modifier
                    }
                    when (currentDest) {
                        KikiDestination.DASHBOARD -> DashboardScreen(
                            viewModel = dashboardVm,
                            activeTimerRunning = timerState.isRunning,
                            activeTimerFormatted = formatSeconds(timerState.remainingSeconds),
                            onOpenTodos = { currentDest = KikiDestination.TODO },
                            onOpenTimer = { currentDest = KikiDestination.TIMER },
                            onOpenHandwriting = { currentDest = KikiDestination.HANDWRITING },
                            onOpenKikiAssistant = { prompt ->
                                if (!prompt.isNullOrBlank()) assistantVm.setInputText(prompt)
                                currentDest = KikiDestination.ASSISTANT
                            },
                            modifier = constrained
                        )
                        KikiDestination.TODO -> TodoScreen(
                            viewModel = todoVm,
                            onOpenHandwritingWithSelection = { selectedIds ->
                                handwritingVm.setSelectedTaskIds(selectedIds)
                                currentDest = KikiDestination.HANDWRITING
                            },
                            modifier = constrained
                        )
                        KikiDestination.HANDWRITING -> HandwritingScreen(
                            viewModel = handwritingVm,
                            modifier = constrained
                        )
                        KikiDestination.TIMER -> TimerScreen(
                            viewModel = timerVm,
                            modifier = constrained
                        )
                        KikiDestination.ASSISTANT -> KikiAssistantScreen(
                            viewModel = assistantVm,
                            onOpenSettings = { currentDest = KikiDestination.SETTINGS },
                            onStartTimer = { mins, label -> timerVm.startCountdownFromAgent(mins, label) },
                            onPrepareHandwriting = { src, custom, heading ->
                                handwritingVm.applyFromKikiCommand(src, custom, heading)
                            },
                            onNavigateToHandwriting = { currentDest = KikiDestination.HANDWRITING },
                            onNavigateToTimer = { currentDest = KikiDestination.TIMER },
                            modifier = constrained
                        )
                        KikiDestination.SETTINGS -> SettingsScreen(
                            viewModel = settingsVm,
                            modifier = constrained
                        )
                    }
                }
            }
        }

        KikiPastelBackdrop {
            if (isLaptop) {
                PermanentNavigationDrawer(
                    drawerContent = {
                        PermanentDrawerSheet(
                            modifier = Modifier.width(220.dp),
                            drawerContainerColor = kiki.creamCard.copy(alpha = 0.92f)
                        ) {
                            Spacer(modifier = Modifier.padding(top = 18.dp))
                            Text(
                                text = "Kiki",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = kiki.blush,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                            )
                            KikiDestination.entries.forEach { dest ->
                                NavigationDrawerItem(
                                    selected = currentDest == dest,
                                    onClick = { currentDest = dest },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) },
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = kiki.blushSoft,
                                        selectedIconColor = kiki.blush,
                                        selectedTextColor = kiki.blushOn
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                ) {
                    Scaffold(containerColor = Color.Transparent) { innerPadding ->
                        contentBlock(Modifier.padding(innerPadding))
                    }
                }
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    topBar = {
                        TopAppBar(
                            title = {
                                val titleText = when {
                                    showTwoColumnNotes -> "Tasks & Handwritten Notes"
                                    currentDest == KikiDestination.DASHBOARD -> "Kiki"
                                    currentDest == KikiDestination.ASSISTANT -> "Kiki Assistant"
                                    else -> currentDest.label
                                }
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (currentDest == KikiDestination.DASHBOARD || currentDest == KikiDestination.ASSISTANT) {
                                        kiki.blush
                                    } else {
                                        MaterialTheme.colorScheme.onBackground
                                    }
                                )
                            },
                            actions = {
                                IconButton(onClick = { currentDest = KikiDestination.SETTINGS }) {
                                    Icon(
                                        Icons.Rounded.Settings,
                                        contentDescription = "Settings",
                                        tint = if (currentDest == KikiDestination.SETTINGS) kiki.blush else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent
                            )
                        )
                    },
                    bottomBar = {
                        if (!isTablet) {
                            NavigationBar(containerColor = kiki.creamCard.copy(alpha = 0.95f)) {
                                primaryTabs.forEach { dest ->
                                    NavigationBarItem(
                                        selected = currentDest == dest,
                                        onClick = { currentDest = dest },
                                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                                        label = { Text(dest.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = kiki.blush,
                                            selectedTextColor = kiki.blush,
                                            indicatorColor = kiki.blushSoft
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isTablet) {
                            NavigationRail(containerColor = kiki.creamCard.copy(alpha = 0.90f)) {
                                KikiDestination.entries.forEach { dest ->
                                    NavigationRailItem(
                                        selected = currentDest == dest,
                                        onClick = { currentDest = dest },
                                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                                        label = { Text(dest.label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = kiki.blush,
                                            selectedTextColor = kiki.blush,
                                            indicatorColor = kiki.blushSoft
                                        )
                                    )
                                }
                            }
                        }
                        contentBlock(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
