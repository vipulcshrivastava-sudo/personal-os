package com.vipul.personalos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vipul.personalos.data.AffirmationRepository
import com.vipul.personalos.data.AffirmationSlot
import com.vipul.personalos.data.NotificationSettings
import com.vipul.personalos.ui.theme.ObsidianColors
import java.util.Locale

@Composable
fun FullScreenAffirmationReader(
    dayOfWeek: Int,
    slot: AffirmationSlot,
    isAlreadyRead: Boolean,
    onMarkRead: () -> Unit,
    onClose: () -> Unit
) {
    val script = AffirmationRepository.getScript(dayOfWeek, slot)
    val scrollState = rememberScrollState()
    val progress = if (scrollState.maxValue > 0) {
        (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
    } else 1f

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = ObsidianColors.Background
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${script.dayName} · ${if (slot == AffirmationSlot.MORNING) "Morning" else "Night"}",
                        color = ObsidianColors.ElectricCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onClose) {
                        Text("Close", color = ObsidianColors.MutedText)
                    }
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = ObsidianColors.NeonEmerald,
                    trackColor = ObsidianColors.ElevatedCard
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = script.title,
                    color = ObsidianColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                ) {
                    Text(
                        text = script.body,
                        color = ObsidianColors.TextPrimary,
                        fontSize = 18.sp,
                        lineHeight = 31.sp
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        onMarkRead()
                        onClose()
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianColors.NeonEmerald,
                        contentColor = Color(0xFF04140B)
                    )
                ) {
                    Text(
                        text = if (isAlreadyRead) "✓ Read (+Win Score Recorded)" else "Mark Read (+Win Score)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsDialog(
    current: NotificationSettings,
    onSave: (NotificationSettings) -> Unit,
    onCopyBackup: () -> Unit,
    onRestoreBackup: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var editingSlot by remember { mutableStateOf<AffirmationSlot?>(null) }
    var morningH by remember { mutableIntStateOf(current.morningHour) }
    var morningM by remember { mutableIntStateOf(current.morningMinute) }
    var nightH by remember { mutableIntStateOf(current.nightHour) }
    var nightM by remember { mutableIntStateOf(current.nightMinute) }
    var showRestoreDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings & Backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Customize daily day-wise affirmation push alerts:", color = ObsidianColors.MutedText, fontSize = 13.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianColors.ElevatedCard)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Morning Affirmation", fontWeight = FontWeight.Bold, color = ObsidianColors.TextPrimary)
                        Text(String.format(Locale.US, "%02d:%02d", morningH, morningM), color = ObsidianColors.ElectricCyan)
                    }
                    TextButton(onClick = { editingSlot = AffirmationSlot.MORNING }) { Text("Edit Time") }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianColors.ElevatedCard)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Night Affirmation", fontWeight = FontWeight.Bold, color = ObsidianColors.TextPrimary)
                        Text(String.format(Locale.US, "%02d:%02d", nightH, nightM), color = ObsidianColors.WarmAmber)
                    }
                    TextButton(onClick = { editingSlot = AffirmationSlot.NIGHT }) { Text("Edit Time") }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text("Offline JSON Backup & Restore:", color = ObsidianColors.MutedText, fontSize = 13.sp)
                OutlinedButton(onClick = onCopyBackup, modifier = Modifier.fillMaxWidth()) {
                    Text("Copy JSON Backup", color = ObsidianColors.ElectricCyan, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = { showRestoreDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Paste & Restore Backup", color = ObsidianColors.NeonEmerald, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(NotificationSettings(morningH, morningM, nightH, nightM))
                onDismiss()
            }) { Text("Save & Schedule") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    editingSlot?.let { slot ->
        val pickerState = rememberTimePickerState(
            initialHour = if (slot == AffirmationSlot.MORNING) morningH else nightH,
            initialMinute = if (slot == AffirmationSlot.MORNING) morningM else nightM,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { editingSlot = null },
            title = { Text(if (slot == AffirmationSlot.MORNING) "Morning Time" else "Night Time") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                Button(onClick = {
                    if (slot == AffirmationSlot.MORNING) {
                        morningH = pickerState.hour
                        morningM = pickerState.minute
                    } else {
                        nightH = pickerState.hour
                        nightM = pickerState.minute
                    }
                    editingSlot = null
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { editingSlot = null }) { Text("Cancel") }
            }
        )
    }

    if (showRestoreDialog) {
        var pastedJson by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Paste & Restore Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pastedJson,
                        onValueChange = {
                            pastedJson = it
                            errorMsg = null
                        },
                        label = { Text("Paste JSON backup text") },
                        maxLines = 6
                    )
                    errorMsg?.let { Text(it, color = ObsidianColors.DangerRed, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (onRestoreBackup(pastedJson)) {
                        showRestoreDialog = false
                        onDismiss()
                    } else {
                        errorMsg = "Invalid JSON backup format."
                    }
                }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun LogWeightDialog(
    initialKg: Float,
    onSave: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf(String.format(Locale.US, "%.1f", initialKg)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Weekly Weight (kg)") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Weight in kg (e.g. 71.1)") }
            )
        },
        confirmButton = {
            Button(onClick = {
                input.toFloatOrNull()?.let { kg ->
                    if (kg in 35f..180f) {
                        onSave(kg)
                        onDismiss()
                    }
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
