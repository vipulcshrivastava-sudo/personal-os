package com.vipul.personalos

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.vipul.personalos.data.AffirmationSlot
import com.vipul.personalos.data.ExerciseMetricType
import com.vipul.personalos.data.PersonalOSStorage
import com.vipul.personalos.data.RolloverClock
import com.vipul.personalos.notifications.NotificationHelper
import com.vipul.personalos.sensors.StepSensorManager
import com.vipul.personalos.ui.screens.DashboardTab
import com.vipul.personalos.ui.screens.FullScreenAffirmationReader
import com.vipul.personalos.ui.screens.GymCutTab
import com.vipul.personalos.ui.screens.LogWeightDialog
import com.vipul.personalos.ui.screens.NotificationSettingsDialog
import com.vipul.personalos.ui.screens.PrepFocusTab
import com.vipul.personalos.ui.theme.ObsidianColors
import com.vipul.personalos.ui.theme.PersonalOSTheme
import com.vipul.personalos.widget.WidgetRefresher
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var deepLinkReaderState by mutableStateOf<Pair<Int, AffirmationSlot>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.scheduleAll(this)
        handleNotificationIntent(intent)

        setContent {
            PersonalOSTheme {
                PersonalOSAppRoot(
                    deepLinkReader = deepLinkReaderState,
                    onConsumeDeepLink = { deepLinkReaderState = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_READER, false) == true) {
            val day = intent.getIntExtra(NotificationHelper.EXTRA_DAY_OF_WEEK, RolloverClock.getActiveDayOfWeek())
            val slotStr = intent.getStringExtra(NotificationHelper.EXTRA_SLOT) ?: AffirmationSlot.MORNING.name
            val slot = runCatching { AffirmationSlot.valueOf(slotStr) }.getOrDefault(AffirmationSlot.MORNING)
            deepLinkReaderState = day to slot
        }
    }
}

@Composable
fun PersonalOSAppRoot(
    deepLinkReader: Pair<Int, AffirmationSlot>?,
    onConsumeDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val storage = remember { PersonalOSStorage(context) }
    var state by remember { mutableStateOf(storage.loadState()) }
    var currentTab by remember { mutableIntStateOf(0) }
    var readerParams by remember { mutableStateOf<Pair<Int, AffirmationSlot>?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun refreshAll() {
        state = storage.loadState()
        WidgetRefresher.refreshAll(context)
    }

    LaunchedEffect(deepLinkReader) {
        if (deepLinkReader != null) {
            readerParams = deepLinkReader
            onConsumeDeepLink()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    LaunchedEffect(Unit) {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.ACTIVITY_RECOGNITION)
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    DisposableEffect(Unit) {
        val sensorMgr = StepSensorManager(context, storage) {
            state = storage.loadState()
        }
        sensorMgr.start()
        onDispose { sensorMgr.stop() }
    }

    Scaffold(
        containerColor = ObsidianColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ObsidianTopHeader(
                displayDate = RolloverClock.getActiveDisplayDate(),
                winScore = state.currentWinScore,
                streak = state.currentStreak,
                isDemoMode = state.isDemoMode,
                onToggleDemo = {
                    if (state.isDemoMode) storage.resetToCleanData() else storage.enableDemoData()
                    refreshAll()
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (state.isDemoMode) "14-day Demo Data loaded" else "Reset to clean zero state"
                        )
                    }
                },
                onOpenSettings = { showSettings = true }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = ObsidianColors.CardSurface,
                contentColor = ObsidianColors.TextPrimary
            ) {
                val tabs = listOf(
                    Triple(0, "Graphs & Hub", Icons.Filled.Assessment),
                    Triple(1, "Gym & Cut", Icons.Filled.FitnessCenter),
                    Triple(2, "Prep & Focus", Icons.Filled.CenterFocusStrong)
                )
                tabs.forEach { (index, label, icon) ->
                    NavigationBarItem(
                        selected = currentTab == index,
                        onClick = { currentTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ObsidianColors.NeonEmerald,
                            selectedTextColor = ObsidianColors.NeonEmerald,
                            unselectedIconColor = ObsidianColors.MutedText,
                            unselectedTextColor = ObsidianColors.MutedText,
                            indicatorColor = ObsidianColors.ElevatedCard
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (currentTab) {
                0 -> DashboardTab(
                    state = state,
                    storage = storage,
                    onOpenAffirmationReader = { dow, slot -> readerParams = dow to slot },
                    onGymChoice = { choice ->
                        storage.updateTodayLog { it.copy(gymChoice = choice) }
                        refreshAll()
                    },
                    onOpenWeightDialog = { showWeightDialog = true },
                    onAddSteps = { delta ->
                        storage.updateTodayLog { it.copy(steps = (it.steps + delta).coerceAtLeast(0)) }
                        refreshAll()
                    },
                    onSetSteps = { target ->
                        storage.updateTodayLog { it.copy(steps = target) }
                        refreshAll()
                    },
                    onSetMood = { mood ->
                        storage.updateTodayLog { it.copy(mood = mood) }
                        refreshAll()
                    },
                    onSyncHealthConnect = {
                        val hcIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.healthdata")
                        if (hcIntent != null) {
                            context.startActivity(hcIntent)
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Health Connect app not installed; hardware step counter active.")
                            }
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_SETTINGS))
                            }
                        }
                    }
                )
                1 -> GymCutTab(
                    state = state,
                    storage = storage,
                    onLogSet = { ex, kg, reps, sec ->
                        storage.logExerciseSet(ex, kg, reps, sec)
                        refreshAll()
                        val msg = if (ex.metricType == ExerciseMetricType.SECONDS) {
                            "Logged ${ex.name}: ${sec}s hold"
                        } else {
                            "Logged ${ex.name}: ${kg}kg × $reps"
                        }
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onAddExercise = { dow, name, metricType, kg, reps, sec, cue ->
                        storage.addCustomExercise(dow, name, metricType, kg, reps, sec, cue)
                        refreshAll()
                    },
                    onDeleteExercise = { id ->
                        storage.deleteExercise(id)
                        refreshAll()
                    },
                    onLogMealEntry = { entry ->
                        storage.logMealEntry(entry)
                        refreshAll()
                    },
                    onUndoLastMeal = {
                        if (storage.undoLastMeal()) refreshAll()
                    },
                    onUndoMealPreset = { preset ->
                        storage.undoMealPreset(preset)
                        refreshAll()
                    },
                    onUpdateToday = { transform ->
                        storage.updateTodayLog(transform = transform)
                        refreshAll()
                    }
                )
                2 -> PrepFocusTab(
                    state = state,
                    onUpdateToday = { transform ->
                        storage.updateTodayLog(transform = transform)
                        refreshAll()
                    },
                    onAddPrepTask = { title ->
                        storage.addPrepTask(title)
                        refreshAll()
                    },
                    onDeletePrepTask = { id ->
                        storage.deletePrepTask(id)
                        refreshAll()
                    }
                )
            }
        }
    }

    readerParams?.let { (dow, slot) ->
        val alreadyRead = if (slot == AffirmationSlot.MORNING) state.todayLog.morningAffirmationRead else state.todayLog.nightAffirmationRead
        FullScreenAffirmationReader(
            dayOfWeek = dow,
            slot = slot,
            isAlreadyRead = alreadyRead,
            onMarkRead = {
                storage.updateTodayLog { log ->
                    if (slot == AffirmationSlot.MORNING) log.copy(morningAffirmationRead = true)
                    else log.copy(nightAffirmationRead = true)
                }
                refreshAll()
            },
            onClose = { readerParams = null }
        )
    }

    if (showSettings) {
        NotificationSettingsDialog(
            current = state.settings,
            onSave = { updated ->
                storage.saveSettings(updated)
                NotificationHelper.scheduleAll(context)
                refreshAll()
            },
            onCopyBackup = {
                val json = storage.exportBackupJson()
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("PersonalOS Backup", json))
                scope.launch { snackbarHostState.showSnackbar("JSON backup copied to clipboard") }
            },
            onRestoreBackup = { pasted ->
                val ok = storage.restoreFromBackupJson(pasted)
                if (ok) {
                    refreshAll()
                    scope.launch { snackbarHostState.showSnackbar("Backup restored successfully") }
                }
                ok
            },
            onDismiss = { showSettings = false }
        )
    }

    if (showWeightDialog) {
        LogWeightDialog(
            initialKg = state.weightEntries.lastOrNull()?.weightKg ?: 76.3f,
            onSave = { kg ->
                storage.addWeeklyWeight(kg)
                refreshAll()
            },
            onDismiss = { showWeightDialog = false }
        )
    }
}

@Composable
private fun ObsidianTopHeader(
    displayDate: String,
    winScore: Int,
    streak: Int,
    isDemoMode: Boolean,
    onToggleDemo: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val sweep by animateFloatAsState(targetValue = (winScore / 100f) * 360f, label = "winRing")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianColors.CardSurface)
            .border(1.dp, ObsidianColors.BorderHairline)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = ObsidianColors.ElevatedCard,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ObsidianColors.NeonEmerald,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                }
                Text("$winScore%", color = ObsidianColors.NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text("PersonalOS", color = ObsidianColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("$displayDate · ${streak}d Streak", color = ObsidianColors.MutedText, fontSize = 12.sp)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleDemo) {
                Icon(
                    imageVector = Icons.Filled.Science,
                    contentDescription = if (isDemoMode) "Reset Real Data" else "Preview Demo Data",
                    tint = if (isDemoMode) ObsidianColors.WarmAmber else ObsidianColors.MutedText
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = ObsidianColors.TextPrimary
                )
            }
        }
    }
}
