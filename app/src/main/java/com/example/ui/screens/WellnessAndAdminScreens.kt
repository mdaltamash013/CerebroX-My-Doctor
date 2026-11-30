package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.IntentHelpers
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.SeverityEmergencyLightBg
import com.example.ui.theme.SeverityEmergencyRed
import com.example.ui.theme.SeverityLowGreen
import com.example.ui.theme.SeverityLowLightBg
import com.example.viewmodel.AppRoute
import com.example.viewmodel.MyDoctorUiState
import kotlinx.coroutines.delay

// Screen 10: Voluntary Mental Wellness Hub
@Composable
fun WellnessHubScreen(
    uiState: MyDoctorUiState,
    onSaveMoodCheckIn: (Int, String, String) -> Unit,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val moods = listOf(1 to "Overwhelmed", 2 to "Stressed", 3 to "Okay", 4 to "Calm", 5 to "Peaceful")
    var selectedMood by remember { mutableIntStateOf(3) }
    var note by remember { mutableStateOf("") }
    var breathingRunning by remember { mutableStateOf(false) }
    var breathingPhase by remember { mutableStateOf("Tap Start for 4-4-4 Grounding Breath") }

    LaunchedEffect(breathingRunning) {
        if (breathingRunning) {
            val phases = listOf("Inhale gently... 4s", "Hold softly... 4s", "Exhale slowly... 4s")
            var idx = 0
            while (breathingRunning) {
                breathingPhase = phases[idx % phases.size]
                delay(4000)
                idx++
            }
        } else {
            breathingPhase = "Tap Start for 4-4-4 Grounding Breath"
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Text("Mental Wellness Hub", style = MaterialTheme.typography.headlineMedium) }

            // Tele-MANAS 24x7 National Helpline Card
            item {
                LiquidGlassCard(tintOverride = SeverityLowLightBg, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tele-MANAS 24×7 Free Helpline", style = MaterialTheme.typography.titleSmall, color = SeverityLowGreen)
                            Text("Confidential counselling in 20+ Indian languages.", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = { IntentHelpers.dialNumber(context, "14416") }) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("14416")
                        }
                    }
                }
            }

            // Voluntary Mood Check-In
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Voluntary Daily Mood Check-In", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            moods.forEach { (score, label) ->
                                FilterChip(
                                    selected = selectedMood == score,
                                    onClick = { selectedMood = score },
                                    label = { Text("$score") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Text(
                            text = "Selected: ${moods.first { it.first == selectedMood }.second}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Optional private reflection (saved locally)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val label = moods.first { it.first == selectedMood }.second
                                onSaveMoodCheckIn(selectedMood, label, note)
                                note = ""
                            },
                            modifier = Modifier.fillMaxWidth().testTag("wellness_save_checkin_btn")
                        ) {
                            Text("Save Check-In (${uiState.wellnessCheckIns.size} logged)")
                        }
                    }
                }
            }

            // Guided 4-4-4 Breathing Card
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Guided Calm Breathing", style = MaterialTheme.typography.titleSmall)
                            Text(breathingPhase, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        OutlinedButton(onClick = { breathingRunning = !breathingRunning }) {
                            Text(if (breathingRunning) "Stop" else "Start")
                        }
                    }
                }
            }

            // Links to Confidential Support Request & Welfare Officer Hub (Screens 11 & 12)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onNavigate(AppRoute.WELLNESS_SUPPORT) },
                        modifier = Modifier.weight(1f).testTag("wellness_open_support_btn")
                    ) {
                        Text("Confidential Support")
                    }
                    OutlinedButton(
                        onClick = { onNavigate(AppRoute.WELLNESS_OFFICER) },
                        modifier = Modifier.weight(1f).testTag("wellness_open_officer_btn")
                    ) {
                        Text("Welfare Officer")
                    }
                }
            }
        }
    }
}

// Screen 11: Confidential Support Request Screen
@Composable
fun WellnessSupportScreen(
    onSubmitRequest: (String, String, String, String, Boolean) -> String?,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var topic by remember { mutableStateOf("") }
    var urgency by remember { mutableStateOf("Standard") }
    var preferredContact by remember { mutableStateOf("Phone Call") }
    var note by remember { mutableStateOf("") }
    var consentGranted by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Confidential Support Request", style = MaterialTheme.typography.headlineMedium) }
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it; errorMsg = null },
                            label = { Text("Topic (e.g. Family stress, sleep, anxiety)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("support_topic_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Standard", "Priority").forEach { u ->
                                FilterChip(selected = urgency == u, onClick = { urgency = u }, label = { Text(u) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Phone Call", "In-Person", "Message").forEach { c ->
                                FilterChip(selected = preferredContact == c, onClick = { preferredContact = c }, label = { Text(c) })
                            }
                        }
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Optional context") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = consentGranted,
                                onCheckedChange = { consentGranted = it; errorMsg = null },
                                modifier = Modifier.testTag("support_consent_checkbox")
                            )
                            Text(
                                "I voluntarily consent to store this confidential request for Welfare Officer review.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (errorMsg != null) {
                            Text(errorMsg!!, color = SeverityEmergencyRed, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                val err = onSubmitRequest(topic, urgency, preferredContact, note, consentGranted)
                                errorMsg = err
                                if (err == null) onNavigateBack()
                            },
                            modifier = Modifier.fillMaxWidth().testTag("support_submit_btn")
                        ) {
                            Text("Submit Confidential Request")
                        }
                    }
                }
            }
        }
    }
}

// Screen 12: Welfare Officer Queue & Append-Only Audit Log
@Composable
fun WellnessOfficerScreen(
    uiState: MyDoctorUiState,
    onAdvanceStatus: (Long, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Welfare Officer Queue & Audit Log", style = MaterialTheme.typography.headlineMedium) }

            item { Text("Support Queue (${uiState.supportRequests.size})", style = MaterialTheme.typography.titleMedium) }
            if (uiState.supportRequests.isEmpty()) {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No open confidential support requests.", modifier = Modifier.padding(14.dp))
                    }
                }
            } else {
                items(uiState.supportRequests, key = { it.id }) { req ->
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("${req.topic} (${req.urgency})", style = MaterialTheme.typography.titleSmall)
                            Text("Contact: ${req.preferredContact} • Status: ${req.status}", style = MaterialTheme.typography.bodySmall)
                            if (req.note.isNotBlank()) Text(req.note, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (req.status == "Open") {
                                    OutlinedButton(onClick = { onAdvanceStatus(req.id, "In Review") }) { Text("Start Review") }
                                }
                                if (req.status != "Resolved") {
                                    Button(onClick = { onAdvanceStatus(req.id, "Resolved") }) { Text("Mark Resolved") }
                                }
                            }
                        }
                    }
                }
            }

            item { Text("Append-Only Audit Log (${uiState.auditLogs.size})", style = MaterialTheme.typography.titleMedium) }
            items(uiState.auditLogs, key = { it.id }) { log ->
                LiquidGlassCard(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${log.action} • ${log.targetId} (${log.actor})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(log.details, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

// Screen 13: Voice, Language & Appearance Settings
@Composable
fun SettingsScreen(
    uiState: MyDoctorUiState,
    onSetLanguage: (String) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetGlassBlur: (Boolean) -> Unit,
    onSetTtsMuted: (Boolean) -> Unit,
    onSetTtsRate: (Float) -> Unit,
    onSetTtsVolume: (Float) -> Unit,
    onSetWakeWord: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = uiState.prefs
    var showSignOutConfirm by remember { mutableStateOf(false) }

    val wakePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onSetWakeWord(true)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Text(uiState.strings.settings, style = MaterialTheme.typography.headlineMedium) }

            // Language & Theme + Low-End Glass Blur Toggle
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Language & Liquid Glass Appearance", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = prefs.languageCode == "en", onClick = { onSetLanguage("en") }, label = { Text("English") })
                            FilterChip(selected = prefs.languageCode == "hi", onClick = { onSetLanguage("hi") }, label = { Text("हिन्दी") })
                        }
                        SettingToggleRow("Dark Aurora Theme", prefs.isDarkMode, onSetDarkMode, "settings_dark_switch")
                        SettingToggleRow("Liquid Glass Translucent Blur (Disable on low-end phones)", prefs.enableGlassBlur, onSetGlassBlur, "settings_blur_switch")
                    }
                }
            }

            // Voice & TTS Controls
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Voice & Speech Output (TTS)", style = MaterialTheme.typography.titleMedium)
                        SettingToggleRow("Mute Spoken Replies", prefs.ttsMuted, onSetTtsMuted, "settings_mute_switch")
                        SettingToggleRow(
                            label = "\"Hey Doctor\" (Foreground Only)",
                            checked = prefs.wakeWordEnabled,
                            onCheckedChange = { enable ->
                                val hasAudio = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (enable && !hasAudio) {
                                    wakePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    onSetWakeWord(enable)
                                }
                            },
                            tag = "settings_wake_switch"
                        )
                        Text("Speech Rate: ${String.format("%.2fx", prefs.ttsRate)}", style = MaterialTheme.typography.bodySmall)
                        Slider(value = prefs.ttsRate, onValueChange = onSetTtsRate, valueRange = 0.5f..1.5f)
                        Text("Speech Volume: ${(prefs.ttsVolume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                        Slider(value = prefs.ttsVolume, onValueChange = onSetTtsVolume, valueRange = 0.1f..1.0f)
                    }
                }
            }

            // Account / Switch Profile (with confirmation)
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prefs.displayName.ifBlank { "Family Guest" }, style = MaterialTheme.typography.titleSmall)
                            Text("Mode: ${prefs.authProvider}", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(
                            onClick = { showSignOutConfirm = true },
                            modifier = Modifier.testTag("settings_signout_btn")
                        ) {
                            Text("Sign Out")
                        }
                    }
                }
            }
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Return to Welcome Screen?") },
            text = { Text("Your local SQLite health records stay on this device, and you can switch profile or language.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SeverityEmergencyRed)
                ) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}

// Screen 14: 6-Scenario Clinical Safety Test Runner
@Composable
fun AdminSafetyTestScreen(
    uiState: MyDoctorUiState,
    onRunAllTests: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        if (uiState.safetyTestResults.isEmpty()) onRunAllTests()
    }

    val passCount = uiState.safetyTestResults.count { it.passed }
    val totalCount = uiState.safetyTestResults.size

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Clinical Safety Test Runner", style = MaterialTheme.typography.headlineSmall)
                        Text("$passCount / $totalCount scenarios passed", style = MaterialTheme.typography.bodySmall, color = SeverityLowGreen)
                    }
                    Button(onClick = onRunAllTests, modifier = Modifier.testTag("admin_run_safety_tests_btn")) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Run All 6")
                    }
                }
            }

            items(uiState.safetyTestResults, key = { it.scenario.id }) { res ->
                LiquidGlassCard(
                    tintOverride = if (res.passed) SeverityLowLightBg else SeverityEmergencyLightBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("#${res.scenario.id} ${res.scenario.title}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = if (res.passed) Icons.Filled.CheckCircle else Icons.Filled.Error,
                                contentDescription = if (res.passed) "Passed" else "Failed",
                                tint = if (res.passed) SeverityLowGreen else SeverityEmergencyRed
                            )
                        }
                        Text("\"${res.scenario.inputUtterance}\"", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Severity: ${res.actualSeverity.name} (expected ${res.scenario.expectedSeverity.name}) • Intent: ${res.actualIntent.name}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}
