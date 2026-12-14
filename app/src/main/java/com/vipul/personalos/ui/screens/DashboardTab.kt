package com.vipul.personalos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vipul.personalos.data.AffirmationRepository
import com.vipul.personalos.data.AffirmationSlot
import com.vipul.personalos.data.CatalogData
import com.vipul.personalos.data.GymChoice
import com.vipul.personalos.data.PersonalOSState
import com.vipul.personalos.data.PersonalOSStorage
import com.vipul.personalos.data.RolloverClock
import com.vipul.personalos.ui.components.ProgressiveOverloadChart
import com.vipul.personalos.ui.components.StepsMoodDualChart
import com.vipul.personalos.ui.components.WeightTrajectoryChart
import com.vipul.personalos.ui.components.WinConsistencyChart
import com.vipul.personalos.ui.theme.ObsidianColors
import java.util.Calendar
import java.util.Locale

@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ObsidianColors.BorderHairline,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianColors.CardSurface, RoundedCornerShape(16.dp))
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
fun DashboardTab(
    state: PersonalOSState,
    storage: PersonalOSStorage,
    onOpenAffirmationReader: (Int, AffirmationSlot) -> Unit,
    onGymChoice: (GymChoice) -> Unit,
    onOpenWeightDialog: () -> Unit,
    onAddSteps: (Int) -> Unit,
    onSetSteps: (Int) -> Unit,
    onSetMood: (Int) -> Unit,
    onSyncHealthConnect: () -> Unit
) {
    val activeScript = AffirmationRepository.getScript(state.activeDayOfWeek, state.activeSlot)
    val isAffRead = if (state.activeSlot == AffirmationSlot.MORNING) {
        state.todayLog.morningAffirmationRead
    } else {
        state.todayLog.nightAffirmationRead
    }

    var stepsRange30D by remember { mutableStateOf(false) }
    var overloadWeeklyMode by remember { mutableStateOf(false) }
    val overloadExercises = remember(state.exerciseTemplates) {
        state.exerciseTemplates.map { it.name }.distinct().ifEmpty { listOf("Bench Press") }
    }
    var selectedExercise by remember(overloadExercises) {
        mutableStateOf(overloadExercises.first())
    }
    var exerciseDropdownOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Time-Aware Affirmation Banner
        item {
            ObsidianCard(
                modifier = Modifier.clickable {
                    onOpenAffirmationReader(state.activeDayOfWeek, state.activeSlot)
                },
                borderColor = if (isAffRead) ObsidianColors.NeonEmerald.copy(alpha = 0.6f) else ObsidianColors.ElectricCyan.copy(alpha = 0.6f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.activeSlot == AffirmationSlot.MORNING) "Morning Affirmation (4 AM – 6:59 PM)" else "Night Affirmation (7 PM – 3:59 AM)",
                        color = ObsidianColors.ElectricCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isAffRead) "✓ Read" else "Tap to Read",
                        color = if (isAffRead) ObsidianColors.NeonEmerald else ObsidianColors.WarmAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = activeScript.title,
                    color = ObsidianColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = activeScript.body,
                    color = ObsidianColors.MutedText,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )
            }
        }

        // 2. Smart Mon-Fri Night Gym Card
        item {
            val isMonFri = RolloverClock.isMonToFri(state.activeDayOfWeek)
            val isNightWindow = RolloverClock.isNightGymWindow()
            ObsidianCard(
                borderColor = if (isNightWindow) ObsidianColors.NeonEmerald.copy(alpha = 0.65f) else ObsidianColors.BorderHairline
            ) {
                if (!isMonFri) {
                    Text("Weekend Recovery", color = ObsidianColors.ElectricCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Weekend Recovery — Hit 10k–15k Steps & let muscles grow.",
                        color = ObsidianColors.MutedText,
                        fontSize = 13.sp
                    )
                } else if (!isNightWindow) {
                    Text("Night Gym Split", color = ObsidianColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Night Gym Opens at 7:00 PM · Today's target: ${AffirmationRepository.getDayName(state.activeDayOfWeek)} Split",
                        color = ObsidianColors.MutedText,
                        fontSize = 13.sp
                    )
                } else {
                    Text(
                        "Are you hitting the gym tonight?",
                        color = ObsidianColors.NeonEmerald,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onGymChoice(GymChoice.TRAINED) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.todayLog.gymChoice == GymChoice.TRAINED) ObsidianColors.NeonEmerald else ObsidianColors.ElevatedCard,
                                contentColor = if (state.todayLog.gymChoice == GymChoice.TRAINED) Color(0xFF04140B) else ObsidianColors.TextPrimary
                            )
                        ) {
                            Text("Trained Tonight", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = { onGymChoice(GymChoice.REST_SKIPPED) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "Rest / Skipped",
                                color = if (state.todayLog.gymChoice == GymChoice.REST_SKIPPED) ObsidianColors.WarmAmber else ObsidianColors.MutedText,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // 3. Graph 1 — Weekly Weight Trajectory
        item {
            val latestKg = state.weightEntries.lastOrNull()?.weightKg ?: 76.3f
            val isSunday = state.activeDayOfWeek == Calendar.SUNDAY
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Weekly Weight Trajectory", color = ObsidianColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("76.3 kg → 60.0 kg · Current: ${String.format(Locale.US, "%.1f", latestKg)} kg", color = ObsidianColors.ElectricCyan, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onOpenWeightDialog,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSunday) ObsidianColors.NeonEmerald else ObsidianColors.ElevatedCard,
                            contentColor = if (isSunday) Color(0xFF04140B) else ObsidianColors.ElectricCyan
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("+ Log Weight", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                WeightTrajectoryChart(entries = state.weightEntries)
            }
        }

        // 4. Graph 2 — Steps vs Mood Dual Chart
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Steps vs. Mood", color = ObsidianColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("${state.todayLog.steps} steps today · ${CatalogData.moodText(state.todayLog.mood)}", color = ObsidianColors.MutedText, fontSize = 12.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(false to "7D", true to "30D").forEach { (is30, label) ->
                            Box(
                                modifier = Modifier
                                    .background(if (stepsRange30D == is30) ObsidianColors.ElectricCyan else ObsidianColors.ElevatedCard, RoundedCornerShape(8.dp))
                                    .clickable { stepsRange30D = is30 }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    label,
                                    color = if (stepsRange30D == is30) Color(0xFF03131C) else ObsidianColors.MutedText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                val slicedLogs = if (stepsRange30D) state.dailyHistory else state.dailyHistory.takeLast(7)
                StepsMoodDualChart(logs = slicedLogs)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onAddSteps(2500) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 6.dp)) {
                        Text("+2,500", color = ObsidianColors.ElectricCyan, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { onSetSteps(10000) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 6.dp)) {
                        Text("10,000", color = ObsidianColors.NeonEmerald, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { onSetSteps(15000) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 6.dp)) {
                        Text("15,000", color = ObsidianColors.WarmAmber, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onSyncHealthConnect, modifier = Modifier.fillMaxWidth()) {
                    Text("Sync / Open Health Connect", color = ObsidianColors.TextPrimary, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CatalogData.moodLabels.forEach { (m, label) ->
                        val active = state.todayLog.mood == m
                        Box(
                            modifier = Modifier
                                .background(if (active) ObsidianColors.NeonEmerald.copy(alpha = 0.2f) else ObsidianColors.ElevatedCard, RoundedCornerShape(10.dp))
                                .border(1.dp, if (active) ObsidianColors.NeonEmerald else ObsidianColors.BorderHairline, RoundedCornerShape(10.dp))
                                .clickable { onSetMood(m) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(label.substringBefore(" "), fontSize = 16.sp)
                        }
                    }
                }
            }
        }

        // 5. Graph 3 — Gym Progressive Overload
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Progressive Overload", color = ObsidianColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(false to "Strength", true to "Volume").forEach { (isVol, label) ->
                            Box(
                                modifier = Modifier
                                    .background(if (overloadWeeklyMode == isVol) ObsidianColors.WarmAmber else ObsidianColors.ElevatedCard, RoundedCornerShape(8.dp))
                                    .clickable { overloadWeeklyMode = isVol }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    label,
                                    color = if (overloadWeeklyMode == isVol) Color(0xFF1A1000) else ObsidianColors.MutedText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                if (!overloadWeeklyMode) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianColors.ElevatedCard, RoundedCornerShape(10.dp))
                                .border(1.dp, ObsidianColors.BorderHairline, RoundedCornerShape(10.dp))
                                .clickable { exerciseDropdownOpen = true }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Exercise: $selectedExercise ▾", color = ObsidianColors.TextPrimary, fontSize = 13.sp)
                        }
                        DropdownMenu(expanded = exerciseDropdownOpen, onDismissRequest = { exerciseDropdownOpen = false }) {
                            overloadExercises.forEach { exName ->
                                DropdownMenuItem(
                                    text = { Text(exName) },
                                    onClick = {
                                        selectedExercise = exName
                                        exerciseDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                val filteredLogs = if (overloadWeeklyMode) {
                    state.exerciseLogs
                } else {
                    state.exerciseLogs.filter { it.exerciseName.equals(selectedExercise, ignoreCase = true) }
                }
                ProgressiveOverloadChart(logs = filteredLogs, isWeeklyVolumeMode = overloadWeeklyMode)
            }
        }

        // 6. Graph 4 — Daily Consistency / Win % Trend (14-Day)
        item {
            val winSeries = state.dailyHistory.map { log ->
                log.dateKey.takeLast(5) to storage.calculateWinScore(log, state.activeDayOfWeek, state.prepTasks.size)
            }
            ObsidianCard {
                Text("Daily Consistency / Win % (14-Day)", color = ObsidianColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Target threshold: 80% daily adherence", color = ObsidianColors.NeonEmerald, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(10.dp))
                WinConsistencyChart(items = winSeries)
            }
        }
    }
}
