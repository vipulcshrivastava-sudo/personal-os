package com.vipul.personalos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vipul.personalos.data.DailyLog
import com.vipul.personalos.data.PersonalOSState
import com.vipul.personalos.ui.theme.ObsidianColors
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun PrepFocusTab(
    state: PersonalOSState,
    onUpdateToday: ((DailyLog) -> DailyLog) -> Unit,
    onAddPrepTask: (String) -> Unit,
    onDeletePrepTask: (String) -> Unit
) {
    var selectedPresetMin by remember { mutableIntStateOf(15) }
    var secondsLeft by remember { mutableIntStateOf(15 * 60) }
    var timerRunning by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
            if (secondsLeft == 0) {
                timerRunning = false
                onUpdateToday { it.copy(focusedPrepMinutes = it.focusedPrepMinutes + selectedPresetMin) }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Prep & Focus Countdown Timer
        item {
            val mins = secondsLeft / 60
            val secs = secondsLeft % 60
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Prep & Focus Timer", color = ObsidianColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Today's Focused Prep: ${state.todayLog.focusedPrepMinutes} min",
                        color = ObsidianColors.ElectricCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 25, 45).forEach { preset ->
                        OutlinedButton(
                            onClick = {
                                timerRunning = false
                                selectedPresetMin = preset
                                secondsLeft = preset * 60
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "${preset}m",
                                color = if (selectedPresetMin == preset) ObsidianColors.NeonEmerald else ObsidianColors.MutedText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = String.format(Locale.US, "%02d:%02d", mins, secs),
                    color = ObsidianColors.NeonEmerald,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { timerRunning = !timerRunning },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianColors.NeonEmerald, contentColor = Color(0xFF04140B))
                    ) {
                        Text(if (timerRunning) "Pause" else "Start", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            timerRunning = false
                            secondsLeft = selectedPresetMin * 60
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset", color = ObsidianColors.TextPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateToday { it.copy(focusedPrepMinutes = it.focusedPrepMinutes + selectedPresetMin) }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+${selectedPresetMin}m Log", color = ObsidianColors.ElectricCyan, fontSize = 12.sp)
                    }
                }
            }
        }

        // 2. No-Shorts / Clean Focus Check-in
        item {
            ObsidianCard(
                borderColor = if (state.todayLog.noShortsCleanFocus) ObsidianColors.NeonEmerald.copy(alpha = 0.6f) else ObsidianColors.BorderHairline
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("No-Shorts / Clean Focus Check-in", color = ObsidianColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Consecutive clean-focus streak: ${state.cleanFocusStreak} days",
                            color = ObsidianColors.WarmAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Switch(
                        checked = state.todayLog.noShortsCleanFocus,
                        onCheckedChange = { checked ->
                            onUpdateToday { it.copy(noShortsCleanFocus = checked) }
                        }
                    )
                }
            }
        }

        // 3. Custom Daily Prep Tasks Checklist
        item {
            ObsidianCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Custom Daily Prep Tasks", color = ObsidianColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showAddTaskDialog = true }) {
                        Text("+ Add Prep Task", color = ObsidianColors.NeonEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(state.prepTasks, key = { it.id }) { task ->
            val checked = state.todayLog.completedPrepTaskIds.contains(task.id)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianColors.CardSurface, RoundedCornerShape(14.dp))
                    .clickable {
                        onUpdateToday { log ->
                            val next = if (checked) {
                                log.completedPrepTaskIds - task.id
                            } else {
                                log.completedPrepTaskIds + task.id
                            }
                            log.copy(completedPrepTaskIds = next)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { isChecked ->
                            onUpdateToday { log ->
                                val next = if (isChecked) {
                                    (log.completedPrepTaskIds + task.id).distinct()
                                } else {
                                    log.completedPrepTaskIds - task.id
                                }
                                log.copy(completedPrepTaskIds = next)
                            }
                        },
                        colors = CheckboxDefaults.colors(checkedColor = ObsidianColors.NeonEmerald)
                    )
                    Text(
                        task.title,
                        color = if (checked) ObsidianColors.NeonEmerald else ObsidianColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                IconButton(onClick = { onDeletePrepTask(task.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete ${task.title}", tint = ObsidianColors.MutedText)
                }
            }
        }
    }

    if (showAddTaskDialog) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("Add Prep Task") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Name") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddPrepTask(title)
                        showAddTaskDialog = false
                    }
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) { Text("Cancel") }
            }
        )
    }
}
