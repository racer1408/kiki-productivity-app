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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventNote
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
import com.kiki.app.ui.analytics.AnalyticsScreen
import com.kiki.app.ui.analytics.AnalyticsViewModel
import com.kiki.app.ui.assistant.KikiAssistantScreen
import com.kiki.app.ui.assistant.KikiAssistantViewModel
import com.kiki.app.ui.components.KikiLoadingScreen
import com.kiki.app.ui.components.KikiPastelBackdrop
import com.kiki.app.ui.dashboard.DashboardScreen
import com.kiki.app.ui.dashboard.DashboardViewModel
import com.kiki.app.ui.planner.PlannerScreen
import com.kiki.app.ui.planner.PlannerViewModel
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
    PLANNER("Plan", Icons.Rounded.EventNote),
    TIMER("Focus", Icons.Rounded.Timer),
    ASSISTANT("Kiki", Icons.Rounded.AutoAwesome),
    ANALYTICS("Insights", Icons.Rounded.BarChart),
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
                delay(500)
                showSplash = false
            }

            KikiTheme(
                themeMode = settings.themeMode,
                accentPalette = settings.accentPalette
            ) {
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
    val plannerVm: PlannerViewModel = viewModel(
        factory = PlannerViewModel.Factory(container.repository)
    )
    val timerVm: TimerViewModel = viewModel(
        factory = TimerViewModel.Factory(
            container.repository,
            container.settingsDataStore,
            container.reminderScheduler
        )
    )
    val assistantVm: KikiAssistantViewModel = viewModel(
        factory = KikiAssistantViewModel.Factory(
            container.repository,
            container.settingsDataStore,
            container.reminderScheduler
        )
    )
    val analyticsVm: AnalyticsViewModel = viewModel(
        factory = AnalyticsViewModel.Factory(container.repository, container.settingsDataStore)
    )
    val settingsVm: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(container.repository, container.settingsDataStore)
    )

    val timerState by timerVm.uiState.collectAsStateWithLifecycle()
    var currentDest by remember { mutableStateOf(KikiDestination.DASHBOARD) }
    val kiki = LocalKikiColors.current

    val phoneTabs = remember {
        listOf(
            KikiDestination.DASHBOARD,
            KikiDestination.TODO,
            KikiDestination.PLANNER,
            KikiDestination.TIMER,
            KikiDestination.ASSISTANT
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth in 600.dp..959.dp
        val isLaptop = maxWidth >= 960.dp

        val contentBlock: @Composable (Modifier) -> Unit = { contentModifier ->
            Box(
                modifier = contentModifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                val constrained = if (isTablet || isLaptop) Modifier.widthIn(max = 820.dp) else Modifier
                when (currentDest) {
                    KikiDestination.DASHBOARD -> DashboardScreen(
                        viewModel = dashboardVm,
                        activeTimerRunning = timerState.isRunning,
                        activeTimerFormatted = formatSeconds(timerState.remainingSeconds),
                        onOpenTodos = { currentDest = KikiDestination.TODO },
                        onOpenTimer = { currentDest = KikiDestination.TIMER },
                        onOpenPlanner = { currentDest = KikiDestination.PLANNER },
                        onOpenKikiAssistant = { currentDest = KikiDestination.ASSISTANT },
                        modifier = constrained
                    )
                    KikiDestination.TODO -> TodoScreen(
                        viewModel = todoVm,
                        onStartFocusForTask = { task ->
                            timerVm.startFocusForTask(task)
                            currentDest = KikiDestination.TIMER
                        },
                        modifier = constrained
                    )
                    KikiDestination.PLANNER -> PlannerScreen(
                        viewModel = plannerVm,
                        onAskKikiToOrganise = { dayOffset ->
                            val prompt = if (dayOffset == 1) {
                                "Kiki, make an editable study and task schedule for tomorrow."
                            } else {
                                "Kiki, organise my day and create an editable schedule."
                            }
                            assistantVm.sendMessage(
                                overrideText = prompt,
                                onStartTimer = { m, l -> timerVm.startCountdownFromAgent(m, l) },
                                onPauseTimer = { timerVm.pauseTimer() },
                                onNavigateToPlanner = { currentDest = KikiDestination.PLANNER },
                                onNavigateToTimer = { currentDest = KikiDestination.TIMER }
                            )
                            currentDest = KikiDestination.ASSISTANT
                        },
                        modifier = constrained
                    )
                    KikiDestination.TIMER -> TimerScreen(
                        viewModel = timerVm,
                        modifier = constrained
                    )
                    KikiDestination.ASSISTANT -> KikiAssistantScreen(
                        viewModel = assistantVm,
                        onStartTimer = { m, l -> timerVm.startCountdownFromAgent(m, l) },
                        onPauseTimer = { timerVm.pauseTimer() },
                        onNavigateToPlanner = { currentDest = KikiDestination.PLANNER },
                        onNavigateToTimer = { currentDest = KikiDestination.TIMER },
                        modifier = constrained
                    )
                    KikiDestination.ANALYTICS -> AnalyticsScreen(
                        viewModel = analyticsVm,
                        modifier = constrained
                    )
                    KikiDestination.SETTINGS -> SettingsScreen(
                        viewModel = settingsVm,
                        modifier = constrained
                    )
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
                                val titleText = when (currentDest) {
                                    KikiDestination.DASHBOARD -> "Kiki"
                                    KikiDestination.ASSISTANT -> "Kiki AI"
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
                                IconButton(onClick = { currentDest = KikiDestination.ANALYTICS }) {
                                    Icon(
                                        Icons.Rounded.BarChart,
                                        contentDescription = "Insights",
                                        tint = if (currentDest == KikiDestination.ANALYTICS) kiki.blush else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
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
                                phoneTabs.forEach { dest ->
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
