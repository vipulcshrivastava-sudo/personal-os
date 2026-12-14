package com.vipul.personalos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vipul.personalos.data.CatalogData
import com.vipul.personalos.data.DailyLog
import com.vipul.personalos.data.ExerciseMetricType
import com.vipul.personalos.data.ExerciseTemplate
import com.vipul.personalos.data.MealLogEntry
import com.vipul.personalos.data.MealPreset
import com.vipul.personalos.data.PersonalOSState
import com.vipul.personalos.data.PersonalOSStorage
import com.vipul.personalos.ui.theme.ObsidianColors
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GymCutTab(
    state: PersonalOSState,
    storage: PersonalOSStorage,
    onLogSet: (ExerciseTemplate, Float, Int, Int) -> Unit,
    onAddExercise: (Int, String, ExerciseMetricType, Float, Int, Int, String) -> Unit,
    onDeleteExercise: (String) -> Unit,
    onLogMealEntry: (MealLogEntry) -> Unit,
    onUndoLastMeal: () -> Unit,
    onUndoMealPreset: (MealPreset) -> Unit,
    onUpdateToday: ((DailyLog) -> DailyLog) -> Unit
) {
    val splitDays = listOf(
        Calendar.MONDAY to "Mon",
        Calendar.TUESDAY to "Tue",
        Calendar.WEDNESDAY to "Wed",
        Calendar.THURSDAY to "Thu",
        Calendar.FRIDAY to "Fri"
    )
    val initialDay = if (state.activeDayOfWeek in Calendar.MONDAY..Calendar.FRIDAY) state.activeDayOfWeek else Calendar.MONDAY
    var selectedSplitDay by remember { mutableIntStateOf(initialDay) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var showCustomKcalDialog by remember { mutableStateOf(false) }

    // Sticky Rest Timer state
    var restSeconds by remember { mutableIntStateOf(0) }
    var restRunning by remember { mutableStateOf(false) }

    LaunchedEffect(restRunning) {
        while (restRunning && restSeconds > 0) {
            delay(1000L)
            restSeconds -= 1
            if (restSeconds == 0) restRunning = false
        }
    }

    val dayExercises = state.exerciseTemplates.filter { it.dayOfWeek == selectedSplitDay }
    val calCap = storage.getCalorieCap(state.todayLog)
    val proteinTarget = 107
    val showDermaRoller = storage.isDermaRollerDay(state.activeDayOfWeek)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section 1: 1,700 kcal Diet Logger with Undo & Custom kcal
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("1,700 kcal Clean Cut Logger", color = ObsidianColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = onUndoLastMeal,
                        enabled = state.todayLog.mealHistory.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "Undo Last",
                            color = if (state.todayLog.mealHistory.isNotEmpty()) ObsidianColors.WarmAmber else ObsidianColors.MutedText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Calories: ${state.todayLog.caloriesKcal} / $calCap kcal · Protein: ${state.todayLog.proteinGrams} / ${proteinTarget}g",
                    color = ObsidianColors.ElectricCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (state.todayLog.caloriesKcal.toFloat() / calCap.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = if (state.todayLog.caloriesKcal > calCap) ObsidianColors.WarmAmber else ObsidianColors.NeonEmerald,
                    trackColor = ObsidianColors.ElevatedCard
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (state.todayLog.proteinGrams.toFloat() / proteinTarget).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = ObsidianColors.ElectricCyan,
                    trackColor = ObsidianColors.ElevatedCard
                )
                Spacer(modifier = Modifier.height(12.dp))
                CatalogData.mealPresets.forEach { meal ->
                    val loggedCount = state.todayLog.loggedMealIds.count { it == meal.id }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(ObsidianColors.ElevatedCard, RoundedCornerShape(12.dp))
                            .clickable {
                                onLogMealEntry(
                                    MealLogEntry(
                                        id = "m_${System.currentTimeMillis()}",
                                        name = meal.name,
                                        kcal = meal.kcal,
                                        protein = meal.protein,
                                        presetId = meal.id
                                    )
                                )
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(meal.name, color = ObsidianColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("${meal.subtitle} · ${meal.kcal} kcal | ${meal.protein}g P", color = ObsidianColors.MutedText, fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (loggedCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .background(ObsidianColors.Background, RoundedCornerShape(8.dp))
                                        .clickable { onUndoMealPreset(meal) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("−", color = ObsidianColors.WarmAmber, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                text = if (loggedCount > 0) "✓ ×$loggedCount" else "+ Log",
                                color = if (loggedCount > 0) ObsidianColors.NeonEmerald else ObsidianColors.ElectricCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onLogMealEntry(MealLogEntry("q100_${System.currentTimeMillis()}", "Quick +100 kcal", 100, 0))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+100 kcal", color = ObsidianColors.TextPrimary, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            onLogMealEntry(MealLogEntry("q250_${System.currentTimeMillis()}", "Quick +250 kcal", 250, 0))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+250 kcal", color = ObsidianColors.TextPrimary, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { showCustomKcalDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ Custom", color = ObsidianColors.ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("14k+ Steps Bonus (+220 kcal)", color = ObsidianColors.TextPrimary, fontSize = 13.sp)
                    Switch(
                        checked = state.todayLog.bonus14kSteps,
                        onCheckedChange = { checked -> onUpdateToday { it.copy(bonus14kSteps = checked) } }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sunday Cheat Meal Mode (2,300 kcal cap)", color = ObsidianColors.TextPrimary, fontSize = 13.sp)
                    Switch(
                        checked = state.todayLog.sundayCheatMode,
                        onCheckedChange = { checked -> onUpdateToday { it.copy(sundayCheatMode = checked) } }
                    )
                }
            }
        }

        // Section 2: Quick Rest Timer Bar + 5-Day Progressive Overload Gym Split
        item {
            ObsidianCard(borderColor = ObsidianColors.ElectricCyan.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Rest Timer", color = ObsidianColors.MutedText, fontSize = 11.sp)
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", restSeconds / 60, restSeconds % 60),
                            color = if (restSeconds > 0) ObsidianColors.NeonEmerald else ObsidianColors.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(45 to "45s", 90 to "90s", 120 to "2m").forEach { (sec, label) ->
                            OutlinedButton(
                                onClick = {
                                    restSeconds = sec
                                    restRunning = true
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(label, color = ObsidianColors.ElectricCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        TextButton(onClick = { restRunning = !restRunning }) {
                            Text(if (restRunning) "Pause" else "Start", color = ObsidianColors.NeonEmerald, fontSize = 12.sp)
                        }
                        TextButton(onClick = {
                            restRunning = false
                            restSeconds = 0
                        }) {
                            Text("Reset", color = ObsidianColors.MutedText, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            ObsidianCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("5-Day Gym Split (Mon–Fri)", color = ObsidianColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showAddExerciseDialog = true }) {
                        Text("+ Add Exercise", color = ObsidianColors.NeonEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    splitDays.forEach { (dow, label) ->
                        val active = selectedSplitDay == dow
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (active) ObsidianColors.NeonEmerald else ObsidianColors.ElevatedCard, RoundedCornerShape(10.dp))
                                .clickable { selectedSplitDay = dow }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (active) Color(0xFF04140B) else ObsidianColors.MutedText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        items(dayExercises, key = { it.id }) { exercise ->
            ExerciseCard(
                exercise = exercise,
                lastSession = state.exerciseLogs.lastOrNull { it.exerciseId == exercise.id },
                onLogSet = onLogSet,
                onDelete = { onDeleteExercise(exercise.id) }
            )
        }

        // Section 3: Daily Non-Negotiables Checklist (Derma Roller ONLY on Sunday & Thursday)
        item {
            ObsidianCard {
                Text("Daily Non-Negotiables", color = ObsidianColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                if (showDermaRoller) {
                    Text("Derma Roller Day · ${state.dermaRollerThisWeekCount} / 2 sessions this week", color = ObsidianColors.WarmAmber, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                val itemsList = buildList {
                    add(Triple("Morning Minoxidil Applied", state.todayLog.minoxidilAm) { v: Boolean -> onUpdateToday { it.copy(minoxidilAm = v) } })
                    add(Triple("Night Minoxidil Applied", state.todayLog.minoxidilPm) { v: Boolean -> onUpdateToday { it.copy(minoxidilPm = v) } })
                    if (showDermaRoller) {
                        add(Triple("Derma Roller Session", state.todayLog.dermaRoller) { v: Boolean -> onUpdateToday { it.copy(dermaRoller = v) } })
                    }
                    add(Triple("2.5g Creatine Taken", state.todayLog.creatine) { v: Boolean -> onUpdateToday { it.copy(creatine = v) } })
                    add(Triple("3.5L Water Goal Hit", state.todayLog.waterGoal) { v: Boolean -> onUpdateToday { it.copy(waterGoal = v) } })
                    add(Triple("Night Wind-Down Complete", state.todayLog.nightWindDown) { v: Boolean -> onUpdateToday { it.copy(nightWindDown = v) } })
                }
                itemsList.forEach { (label, checked, onChange) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onChange(!checked) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = onChange,
                            colors = CheckboxDefaults.colors(checkedColor = ObsidianColors.NeonEmerald)
                        )
                        Text(label, color = if (checked) ObsidianColors.NeonEmerald else ObsidianColors.TextPrimary, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    if (showCustomKcalDialog) {
        var foodName by remember { mutableStateOf("") }
        var kcalText by remember { mutableStateOf("") }
        var protText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomKcalDialog = false },
            title = { Text("Add Custom Calories") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kcalText,
                        onValueChange = { kcalText = it },
                        label = { Text("Calories (kcal) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = foodName,
                        onValueChange = { foodName = it },
                        label = { Text("Food Name (optional)") }
                    )
                    OutlinedTextField(
                        value = protText,
                        onValueChange = { protText = it },
                        label = { Text("Protein (g, optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val kcal = kcalText.toIntOrNull()
                    if (kcal != null && kcal > 0) {
                        val prot = protText.toIntOrNull() ?: 0
                        onLogMealEntry(
                            MealLogEntry(
                                id = "custom_${System.currentTimeMillis()}",
                                name = foodName.ifBlank { "Custom Entry" },
                                kcal = kcal,
                                protein = prot
                            )
                        )
                        showCustomKcalDialog = false
                    }
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomKcalDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddExerciseDialog) {
        var newName by remember { mutableStateOf("") }
        var metricType by remember { mutableStateOf(ExerciseMetricType.WEIGHT_REPS) }
        var newWeight by remember { mutableStateOf("10.0") }
        var newReps by remember { mutableStateOf("10") }
        var newSeconds by remember { mutableStateOf("30") }
        var newCue by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddExerciseDialog = false },
            title = { Text("Add Exercise to Split") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Exercise Name") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ExerciseMetricType.WEIGHT_REPS to "Weight × Reps",
                            ExerciseMetricType.SECONDS to "Hold (Seconds)"
                        ).forEach { (type, lbl) ->
                            OutlinedButton(
                                onClick = { metricType = type },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    lbl,
                                    color = if (metricType == type) ObsidianColors.NeonEmerald else ObsidianColors.MutedText,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    if (metricType == ExerciseMetricType.WEIGHT_REPS) {
                        OutlinedTextField(
                            value = newWeight,
                            onValueChange = { newWeight = it },
                            label = { Text("Starting kg") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        OutlinedTextField(
                            value = newReps,
                            onValueChange = { newReps = it },
                            label = { Text("Target Reps") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    } else {
                        OutlinedTextField(
                            value = newSeconds,
                            onValueChange = { newSeconds = it },
                            label = { Text("Target Hold (Sec)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    OutlinedTextField(value = newCue, onValueChange = { newCue = it }, label = { Text("Form Cue") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        onAddExercise(
                            selectedSplitDay,
                            newName,
                            metricType,
                            newWeight.toFloatOrNull() ?: 10f,
                            newReps.toIntOrNull() ?: 10,
                            newSeconds.toIntOrNull() ?: 30,
                            newCue
                        )
                        showAddExerciseDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddExerciseDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ExerciseCard(
    exercise: ExerciseTemplate,
    lastSession: com.vipul.personalos.data.ExerciseSessionLog?,
    onLogSet: (ExerciseTemplate, Float, Int, Int) -> Unit,
    onDelete: () -> Unit
) {
    var weightKg by remember(exercise.id, lastSession) {
        mutableFloatStateOf(lastSession?.weightKg ?: exercise.defaultWeightKg)
    }
    var reps by remember(exercise.id, lastSession) {
        mutableIntStateOf(lastSession?.reps ?: exercise.defaultReps)
    }
    var seconds by remember(exercise.id, lastSession) {
        mutableIntStateOf(lastSession?.seconds?.takeIf { it > 0 } ?: exercise.defaultSeconds)
    }
    var showWeightInput by remember { mutableStateOf(false) }
    var showSecondsInput by remember { mutableStateOf(false) }

    // Mini hold stopwatch for isometric exercises
    var holdRunning by remember { mutableStateOf(false) }
    var holdElapsed by remember { mutableIntStateOf(0) }
    LaunchedEffect(holdRunning) {
        while (holdRunning) {
            delay(1000L)
            holdElapsed += 1
        }
    }

    ObsidianCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(exercise.name, color = ObsidianColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(exercise.cue, color = ObsidianColors.MutedText, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(4.dp))
                val lastLabel = if (exercise.metricType == ExerciseMetricType.SECONDS) {
                    val s = lastSession?.seconds?.takeIf { it > 0 } ?: exercise.defaultSeconds
                    if (lastSession != null) "Last Session: ${s}s hold" else "Last Session: ${s}s hold (ref)"
                } else {
                    if (lastSession != null) {
                        "Last Session: ${lastSession.weightKg} kg × ${lastSession.reps}"
                    } else {
                        "Last Session: ${exercise.defaultWeightKg} kg × ${exercise.defaultReps} (ref)"
                    }
                }
                Text(lastLabel, color = ObsidianColors.WarmAmber, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete ${exercise.name}", tint = ObsidianColors.MutedText)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (exercise.metricType == ExerciseMetricType.SECONDS) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f).background(ObsidianColors.ElevatedCard, RoundedCornerShape(10.dp)).padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { seconds = (seconds - 5).coerceAtLeast(5) }) { Text("-5s", color = ObsidianColors.TextPrimary) }
                    Text(
                        "${seconds}s",
                        color = ObsidianColors.NeonEmerald,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { showSecondsInput = true }
                    )
                    TextButton(onClick = { seconds += 5 }) { Text("+5s", color = ObsidianColors.TextPrimary) }
                }

                OutlinedButton(
                    onClick = {
                        if (holdRunning) {
                            holdRunning = false
                            if (holdElapsed > 0) seconds = holdElapsed
                        } else {
                            holdElapsed = 0
                            holdRunning = true
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text(
                        if (holdRunning) "Stop (${holdElapsed}s)" else "Hold Timer",
                        color = ObsidianColors.ElectricCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = { onLogSet(exercise, 0f, 0, seconds) },
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.NeonEmerald, contentColor = Color(0xFF04140B)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("Log Hold", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f).background(ObsidianColors.ElevatedCard, RoundedCornerShape(10.dp)).padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { weightKg = ((weightKg - 0.5f).coerceAtLeast(0f) * 2f).roundToInt() / 2f }) {
                        Text("−", color = ObsidianColors.TextPrimary)
                    }
                    Text(
                        "${weightKg}kg",
                        color = ObsidianColors.ElectricCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { showWeightInput = true }
                    )
                    TextButton(onClick = { weightKg = ((weightKg + 0.5f) * 2f).roundToInt() / 2f }) {
                        Text("+", color = ObsidianColors.TextPrimary)
                    }
                }
                Row(
                    modifier = Modifier.weight(1f).background(ObsidianColors.ElevatedCard, RoundedCornerShape(10.dp)).padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { reps = (reps - 1).coerceAtLeast(1) }) { Text("−", color = ObsidianColors.TextPrimary) }
                    Text("${reps} reps", color = ObsidianColors.NeonEmerald, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { reps += 1 }) { Text("+", color = ObsidianColors.TextPrimary) }
                }
                Button(
                    onClick = { onLogSet(exercise, weightKg, reps, 0) },
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.NeonEmerald, contentColor = Color(0xFF04140B)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("Log Set", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showWeightInput) {
        var text by remember { mutableStateOf(weightKg.toString()) }
        AlertDialog(
            onDismissRequest = { showWeightInput = false },
            title = { Text("Enter Exact Weight (kg)") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Weight in kg") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            },
            confirmButton = {
                Button(onClick = {
                    text.toFloatOrNull()?.let { weightKg = it.coerceAtLeast(0f) }
                    showWeightInput = false
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showWeightInput = false }) { Text("Cancel") }
            }
        )
    }

    if (showSecondsInput) {
        var text by remember { mutableStateOf(seconds.toString()) }
        AlertDialog(
            onDismissRequest = { showSecondsInput = false },
            title = { Text("Enter Hold Duration (Sec)") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Seconds") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                Button(onClick = {
                    text.toIntOrNull()?.let { seconds = it.coerceAtLeast(1) }
                    showSecondsInput = false
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showSecondsInput = false }) { Text("Cancel") }
            }
        )
    }
}
